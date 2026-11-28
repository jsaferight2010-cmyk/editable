package dev.editable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Locale;

/**
 * Builds the list of everything editable (straight from the game's registries, so every mod's
 * attributes, enchantments, effects and gamerules are included) and applies changes.
 */
public final class EditService {

	public static boolean canEdit(ServerPlayer p, MinecraftServer server) {
		if (!server.isDedicatedServer()) return true; // singleplayer / LAN host world: always allowed
		return p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	// ------------------------------------------------------------------ build

	public static String build(ServerPlayer player, int entityId, String tab) {
		JsonObject root = new JsonObject();
		JsonArray list = new JsonArray();
		root.addProperty("tab", tab);
		root.addProperty("entityId", entityId);
		MinecraftServer server = player.level().getServer();
		switch (tab) {
			case "target" -> {
				Entity e = entityId >= 0 ? player.level().getEntity(entityId) : null;
				if (e == null) { root.addProperty("title", "Nothing targeted (look at a mob and press the key)"); break; }
				root.addProperty("title", "Editing: " + e.getDisplayName().getString());
				entityEntries(list, e, true);
			}
			case "you" -> {
				root.addProperty("title", "Editing: you (" + player.getName().getString() + ")");
				playerEntries(list, player);
				entityEntries(list, player, false);
			}
			case "item" -> {
				ItemStack s = player.getMainHandItem();
				root.addProperty("title", s.isEmpty() ? "Hold an item in your main hand to edit it" : "Editing item: " + s.getHoverName().getString());
				if (!s.isEmpty()) itemEntries(list, s, server);
			}
			case "world" -> {
				root.addProperty("title", "Editing: the world");
				worldEntries(list);
			}
			case "rules" -> {
				root.addProperty("title", "Editing: gamerules (every rule, including other mods')");
				GameRules rules = server.getGameRules();
				rules.availableRules().forEach(r -> add(list, "rule:" + r.id(), r.id(), r.getDescriptionId(),
						rules.getAsString(r), r.valueClass() == Boolean.class ? "bool" : "int", "Gamerules"));
			}
			default -> root.addProperty("title", "?");
		}
		root.add("entries", list);
		return root.toString();
	}

	private static void add(JsonArray list, String key, String label, String labelKey, String value, String type, String group) {
		JsonObject o = new JsonObject();
		o.addProperty("k", key);
		o.addProperty("l", label);
		if (labelKey != null) o.addProperty("lk", labelKey);
		o.addProperty("v", value);
		o.addProperty("t", type);
		o.addProperty("g", group);
		list.add(o);
	}

	private static String num(double d) {
		if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
		return String.format(Locale.ROOT, "%.4f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
	}

	private static void entityEntries(JsonArray list, Entity e, boolean offerType) {
		String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		if (e instanceof LivingEntity le) {
			add(list, "health", "Health", null, num(le.getHealth()), "num", "Basics");
			for (Identifier id : BuiltInRegistries.ATTRIBUTE.keySet()) {
				Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow();
				AttributeInstance inst = le.getAttribute(h);
				if (inst == null) continue;
				add(list, "attr:" + id, id.toString(), h.value().getDescriptionId(), num(inst.getBaseValue()), "num", "Traits (attributes)");
				if (offerType && !(e instanceof Player)) {
					add(list, "typeattr:" + id, "ALL " + typeId + ": " + id, null,
							num(WorldSettings.INSTANCE.typeAttributes.getOrDefault(typeId, java.util.Map.of()).getOrDefault(id.toString(), inst.getBaseValue())),
							"num", "Every " + typeId);
				}
			}
			for (Identifier id : BuiltInRegistries.MOB_EFFECT.keySet()) {
				Holder<MobEffect> h = BuiltInRegistries.MOB_EFFECT.get(id).orElseThrow();
				MobEffectInstance cur = le.getActiveEffectsMap().get(h);
				add(list, "effect:" + id, id.toString(), h.value().getDescriptionId(), cur == null ? "0" : String.valueOf(cur.getAmplifier() + 1), "int", "Effects (level, 0 = off)");
			}
		}
		add(list, "name", "Custom name", null, e.hasCustomName() ? e.getCustomName().getString() : "", "text", "Basics");
		add(list, "glow", "Glowing", null, String.valueOf(e.hasGlowingTag()), "bool", "Basics");
		add(list, "nograv", "No gravity", null, String.valueOf(e.isNoGravity()), "bool", "Basics");
		add(list, "silent", "Silent", null, String.valueOf(e.isSilent()), "bool", "Basics");
		add(list, "fire", "Set on fire (seconds)", null, "0", "num", "Basics");
		add(list, "frozen", "Frozen (ticks)", null, "0", "int", "Basics");
		if (e instanceof Mob m) {
			add(list, "noai", "No AI (statue)", null, String.valueOf(m.isNoAi()), "bool", "Basics");
			add(list, "persist", "Never despawn", null, String.valueOf(m.isPersistenceRequired()), "bool", "Basics");
			add(list, "baby", "Baby", null, String.valueOf(m.isBaby()), "bool", "Basics");
		}
	}

	private static void playerEntries(JsonArray list, ServerPlayer p) {
		var a = p.getAbilities();
		add(list, "ab:mayfly", "Can fly", null, String.valueOf(a.mayfly), "bool", "Abilities");
		add(list, "ab:flying", "Flying now", null, String.valueOf(a.flying), "bool", "Abilities");
		add(list, "ab:invulnerable", "Invulnerable", null, String.valueOf(a.invulnerable), "bool", "Abilities");
		add(list, "ab:instabuild", "Instant build (creative)", null, String.valueOf(a.instabuild), "bool", "Abilities");
		add(list, "ab:flyspeed", "Fly speed", null, num(a.getFlyingSpeed()), "num", "Abilities");
		add(list, "ab:walkspeed", "Walk speed (field of view)", null, num(a.getWalkingSpeed()), "num", "Abilities");
		add(list, "food", "Food level", null, String.valueOf(p.getFoodData().getFoodLevel()), "int", "Abilities");
		add(list, "saturation", "Saturation", null, num(p.getFoodData().getSaturationLevel()), "num", "Abilities");
		add(list, "xplevel", "XP level", null, String.valueOf(p.experienceLevel), "int", "Abilities");
	}

	private static void itemEntries(JsonArray list, ItemStack s, MinecraftServer server) {
		add(list, "item:count", "Count", null, String.valueOf(s.getCount()), "int", "Item");
		add(list, "item:name", "Name", null, s.has(DataComponents.CUSTOM_NAME) ? s.getHoverName().getString() : "", "text", "Item");
		add(list, "item:maxstack", "Max stack size (game limit 1-99)", null, String.valueOf(s.getOrDefault(DataComponents.MAX_STACK_SIZE, 64)), "int", "Item");
		add(list, "item:maxdamage", "Max durability", null, String.valueOf(s.getOrDefault(DataComponents.MAX_DAMAGE, 0)), "int", "Item");
		add(list, "item:damage", "Damage taken", null, String.valueOf(s.getDamageValue()), "int", "Item");
		add(list, "item:unbreakable", "Unbreakable", null, String.valueOf(s.has(DataComponents.UNBREAKABLE)), "bool", "Item");
		add(list, "item:glint", "Enchanted glow", null, String.valueOf(s.getOrDefault(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false)), "bool", "Item");

		Registry<Enchantment> ench = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var cur = EnchantmentHelper.getEnchantmentsForCrafting(s);
		for (Identifier id : ench.keySet()) {
			Holder<Enchantment> h = ench.get(id).orElseThrow();
			String lk = h.value().description().getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
			add(list, "ench:" + id, id.toString(), lk, String.valueOf(cur.getLevel(h)), "int", "Enchantments (0-255, 0 = remove)");
		}
		ItemAttributeModifiers mods = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		for (Identifier id : BuiltInRegistries.ATTRIBUTE.keySet()) {
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow();
			Identifier mid = modId(id);
			double amount = 0;
			for (var entry : mods.modifiers()) if (entry.modifier().is(mid)) amount = entry.modifier().amount();
			add(list, "itemattr:" + id, id.toString(), h.value().getDescriptionId(), num(amount), "num", "Item gives you (added when held/worn)");
		}
	}

	private static void worldEntries(JsonArray list) {
		WorldSettings w = WorldSettings.INSTANCE;
		add(list, "w:explosionSize", "Explosion size (x)", null, num(w.explosionSize), "num", "World");
		add(list, "w:explosionFire", "Explosion fire (0 vanilla, 1 always, 2 never)", null, String.valueOf(w.explosionFire), "int", "World");
		add(list, "w:damageToPlayers", "Damage players take (x)", null, num(w.damageToPlayers), "num", "World");
		add(list, "w:damageToMobs", "Damage mobs take (x)", null, num(w.damageToMobs), "num", "World");
		add(list, "w:damageByPlayers", "Damage players deal (x)", null, num(w.damageByPlayers), "num", "World");
		add(list, "w:durabilityWear", "Item wear speed (x, 0 = never breaks)", null, num(w.durabilityWear), "num", "World");
		add(list, "w:xpMultiplier", "XP gained (x)", null, num(w.xpMultiplier), "num", "World");
		add(list, "w:hungerMultiplier", "Hunger speed (x)", null, num(w.hungerMultiplier), "num", "World");
		add(list, "w:mobDropMultiplier", "Mob drops (x)", null, num(w.mobDropMultiplier), "num", "World");
		add(list, "w:gameSpeed", "Game speed (ticks per second, 20 normal)", null, num(w.gameSpeed), "num", "World");
		add(list, "cmd:time", "Set time of day (0-24000)", null, "", "int", "World actions");
		add(list, "cmd:weather", "Set weather (clear / rain / thunder)", null, "", "text", "World actions");
	}

	static Identifier modId(Identifier attr) {
		return Identifier.fromNamespaceAndPath("editable", "item/" + attr.getNamespace() + "/" + attr.getPath());
	}

	// ------------------------------------------------------------------ apply

	/** @return error message, or null when it worked */
	public static String apply(ServerPlayer player, int entityId, String tab, String key, String value) {
		MinecraftServer server = player.level().getServer();
		try {
			if (key.startsWith("w:")) return world(key.substring(2), value, server);
			if (key.startsWith("rule:")) return rule(key.substring(5), value, server);
			if (key.startsWith("cmd:")) return command(player, key.substring(4), value, server);
			if (key.startsWith("item:") || key.startsWith("ench:") || key.startsWith("itemattr:")) return item(player.getMainHandItem(), key, value, server);
			Entity e = tab.equals("you") ? player : player.level().getEntity(entityId);
			if (e == null) return "That entity is gone";
			if (key.startsWith("ab:") || key.equals("food") || key.equals("saturation") || key.equals("xplevel")) return playerValue(player, key, value);
			return entity(player, e, key, value, server);
		} catch (NumberFormatException ex) {
			return "Not a number: " + value;
		} catch (Throwable t) {
			Editable.LOG.warn("Edit {}={} failed", key, value, t);
			return "Couldn't change that: " + t.getMessage();
		}
	}

	private static double d(String v) {
		double x = Double.parseDouble(v.trim());
		if (Double.isNaN(x)) throw new NumberFormatException(v);
		return x;
	}

	private static int i(String v) { return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(d(v)))); }

	private static boolean b(String v) { return v.trim().equalsIgnoreCase("true") || v.trim().equals("1") || v.trim().equalsIgnoreCase("on"); }

	private static String world(String k, String v, MinecraftServer server) {
		WorldSettings w = WorldSettings.INSTANCE;
		switch (k) {
			case "explosionSize" -> w.explosionSize = d(v);
			case "explosionFire" -> w.explosionFire = i(v);
			case "damageToPlayers" -> w.damageToPlayers = d(v);
			case "damageToMobs" -> w.damageToMobs = d(v);
			case "damageByPlayers" -> w.damageByPlayers = d(v);
			case "durabilityWear" -> w.durabilityWear = d(v);
			case "xpMultiplier" -> w.xpMultiplier = d(v);
			case "hungerMultiplier" -> w.hungerMultiplier = d(v);
			case "mobDropMultiplier" -> w.mobDropMultiplier = d(v);
			case "gameSpeed" -> { w.gameSpeed = Math.max(0.1, d(v)); server.tickRateManager().setTickRate((float) w.gameSpeed); }
			default -> { return "Unknown world setting"; }
		}
		WorldSettings.save();
		return null;
	}

	private static String rule(String id, String v, MinecraftServer server) {
		GameRules rules = server.getGameRules();
		for (GameRule<?> r : rules.availableRules().toList()) {
			if (sameRule(r, id)) return setRule(rules, r, v, server) ? null : "Bad value for " + id;
		}
		return "Unknown gamerule";
	}

	/** Accepts "keep_inventory", "keepInventory" and "minecraft:keep_inventory" alike. */
	private static boolean sameRule(GameRule<?> r, String id) {
		String want = norm(id);
		return norm(r.id()).equals(want) || norm(r.getIdentifier().toString()).equals(want) || norm(r.getIdentifier().getPath()).equals(want);
	}

	private static String norm(String s) {
		String x = s.toLowerCase(Locale.ROOT);
		if (x.startsWith("minecraft:")) x = x.substring(10);
		return x.replace("_", "");
	}

	private static <T> boolean setRule(GameRules rules, GameRule<T> rule, String v, MinecraftServer server) {
		var parsed = rule.deserialize(v.trim()).result();
		if (parsed.isEmpty()) return false;
		rules.set(rule, parsed.get(), server);
		return true;
	}

	private static String command(ServerPlayer p, String k, String v, MinecraftServer server) {
		String cmd = switch (k) {
			case "time" -> "time set " + i(v);
			case "weather" -> "weather " + v.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
			default -> null;
		};
		if (cmd == null) return "Unknown action";
		server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(LevelBasedPermissionSet.OWNER), cmd);
		return null;
	}

	private static String playerValue(ServerPlayer p, String k, String v) {
		var a = p.getAbilities();
		switch (k) {
			case "ab:mayfly" -> { a.mayfly = b(v); if (!a.mayfly) a.flying = false; }
			case "ab:flying" -> a.flying = b(v) && a.mayfly;
			case "ab:invulnerable" -> a.invulnerable = b(v);
			case "ab:instabuild" -> a.instabuild = b(v);
			case "ab:flyspeed" -> a.setFlyingSpeed((float) d(v));
			case "ab:walkspeed" -> a.setWalkingSpeed((float) d(v));
			case "food" -> p.getFoodData().setFoodLevel(i(v));
			case "saturation" -> p.getFoodData().setSaturation((float) d(v));
			case "xplevel" -> p.giveExperienceLevels(i(v) - p.experienceLevel);
			default -> { return "Unknown setting"; }
		}
		p.onUpdateAbilities();
		return null;
	}

	private static String entity(ServerPlayer player, Entity e, String k, String v, MinecraftServer server) {
		if (k.startsWith("attr:") || k.startsWith("typeattr:")) {
			boolean all = k.startsWith("typeattr:");
			Identifier id = Identifier.parse(k.substring(all ? 9 : 5));
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
			if (h == null) return "Unknown attribute";
			double val = d(v);
			if (all) {
				String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
				WorldSettings.INSTANCE.typeAttributes.computeIfAbsent(typeId, t -> new java.util.LinkedHashMap<>()).put(id.toString(), val);
				WorldSettings.save();
				// apply now to every loaded mob of this type near the player (the rest get it when they load)
				for (LivingEntity le : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(512),
						x -> x.getType() == e.getType())) TypeRules.setBase(le, h, val);
				return null;
			}
			if (!(e instanceof LivingEntity le)) return "Only living things have traits";
			TypeRules.setBase(le, h, val);
			return null;
		}
		if (k.startsWith("effect:")) {
			if (!(e instanceof LivingEntity le)) return "Only living things can have effects";
			Holder<MobEffect> h = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(k.substring(7))).orElse(null);
			if (h == null) return "Unknown effect";
			int level = i(v);
			if (level <= 0) le.removeEffect(h);
			else le.addEffect(new MobEffectInstance(h, -1, Math.min(level, 256) - 1)); // -1 = forever
			return null;
		}
		switch (k) {
			case "health" -> { if (e instanceof LivingEntity le) le.setHealth((float) d(v)); }
			case "name" -> { if (v.isBlank()) { e.setCustomName(null); e.setCustomNameVisible(false); } else { e.setCustomName(Component.literal(v)); e.setCustomNameVisible(true); } }
			case "glow" -> e.setGlowingTag(b(v));
			case "nograv" -> e.setNoGravity(b(v));
			case "silent" -> e.setSilent(b(v));
			case "fire" -> e.igniteForSeconds((float) d(v));
			case "frozen" -> e.setTicksFrozen(i(v));
			case "noai" -> { if (e instanceof Mob m) m.setNoAi(b(v)); }
			case "persist" -> { if (e instanceof Mob m && b(v)) m.setPersistenceRequired(); }
			case "baby" -> { if (e instanceof Mob m) m.setBaby(b(v)); }
			default -> { return "Unknown setting"; }
		}
		return null;
	}

	private static String item(ItemStack s, String k, String v, MinecraftServer server) {
		if (s.isEmpty()) return "Hold an item first";
		if (k.startsWith("ench:")) {
			Registry<Enchantment> ench = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			Holder<Enchantment> h = ench.get(Identifier.parse(k.substring(5))).orElse(null);
			if (h == null) return "Unknown enchantment";
			int level = Math.max(0, Math.min(255, i(v)));
			EnchantmentHelper.updateEnchantments(s, m -> m.set(h, level));
			return null;
		}
		if (k.startsWith("itemattr:")) {
			Identifier id = Identifier.parse(k.substring(9));
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
			if (h == null) return "Unknown attribute";
			Identifier mid = modId(id);
			ItemAttributeModifiers cur = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			var kept = new java.util.ArrayList<ItemAttributeModifiers.Entry>();
			for (var entry : cur.modifiers()) if (!entry.modifier().is(mid)) kept.add(entry);
			ItemAttributeModifiers next = new ItemAttributeModifiers(kept);
			double amount = d(v);
			if (amount != 0) next = next.withModifierAdded(h, new AttributeModifier(mid, amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY);
			s.set(DataComponents.ATTRIBUTE_MODIFIERS, next);
			return null;
		}
		switch (k) {
			case "item:count" -> s.setCount(Math.max(1, i(v)));
			case "item:name" -> { if (v.isBlank()) s.remove(DataComponents.CUSTOM_NAME); else s.set(DataComponents.CUSTOM_NAME, Component.literal(v)); }
			case "item:maxstack" -> {
				int n = Math.max(1, Math.min(99, i(v)));
				if (n > 1 && s.has(DataComponents.MAX_DAMAGE)) return "Items with durability can only stack to 1 (set max durability to 0 first)";
				s.set(DataComponents.MAX_STACK_SIZE, n);
			}
			case "item:maxdamage" -> {
				int n = i(v);
				if (n <= 0) { s.remove(DataComponents.MAX_DAMAGE); s.remove(DataComponents.DAMAGE); }
				else { s.set(DataComponents.MAX_STACK_SIZE, 1); if (s.getCount() > 1) s.setCount(1); s.set(DataComponents.MAX_DAMAGE, n); }
			}
			case "item:damage" -> s.setDamageValue(Math.max(0, i(v)));
			case "item:unbreakable" -> { if (b(v)) s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE); else s.remove(DataComponents.UNBREAKABLE); }
			case "item:glint" -> s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, b(v));
			default -> { return "Unknown item setting"; }
		}
		return null;
	}
}

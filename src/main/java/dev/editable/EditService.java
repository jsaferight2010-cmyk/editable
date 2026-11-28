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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Builds the list of everything editable (straight from the game's registries, so every mod's traits,
 * enchantments, effects and gamerules are included) with plain-English names, hints and a "normal"
 * value for the reset button, and applies changes. There are no limits on any number.
 */
public final class EditService {

	public static boolean canEdit(ServerPlayer p, MinecraftServer server) {
		if (!server.isDedicatedServer()) return true; // singleplayer / LAN host world: always allowed
		return p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	// ------------------------------------------------------------------ the list

	/** One editable thing. label: shown as-is; labelKey: translated by the client when there's no friendly name. */
	private static final class E {
		String key, label, labelKey, value, type, group, def, hint;
		String[][] options;
		E(String key, String label, String value, String type, String group) { this.key = key; this.label = label; this.value = value; this.type = type; this.group = group; }
		E lk(String k) { labelKey = k; return this; }
		E d(String v) { def = v; return this; }
		E h(String v) { hint = v; return this; }
		E o(String[][] v) { options = v; return this; }
	}

	public static String build(ServerPlayer player, int entityId, String tab) {
		JsonObject root = new JsonObject();
		List<E> list = new ArrayList<>();
		root.addProperty("tab", tab);
		root.addProperty("entityId", entityId);
		MinecraftServer server = player.level().getServer();
		switch (tab) {
			case "target" -> {
				Entity e = entityId >= 0 ? player.level().getEntity(entityId) : null;
				if (e == null) { root.addProperty("title", "Look at a mob and press the edit key to change it"); break; }
				root.addProperty("title", "Changing: " + e.getDisplayName().getString());
				entityEntries(list, e, true);
			}
			case "you" -> {
				root.addProperty("title", "Changing: you (" + player.getName().getString() + ")");
				playerEntries(list, player);
				entityEntries(list, player, false);
			}
			case "item" -> {
				ItemStack s = player.getMainHandItem();
				root.addProperty("title", s.isEmpty() ? "Hold an item in your hand to change it" : "Changing: " + s.getHoverName().getString());
				if (!s.isEmpty()) itemEntries(list, s, server);
			}
			case "world" -> {
				root.addProperty("title", "Changing: the whole world");
				worldEntries(list, server);
			}
			case "rules" -> {
				root.addProperty("title", "Game rules (every rule, including other mods')");
				GameRules rules = server.getGameRules();
				rules.availableRules().forEach(r -> list.add(new E("rule:" + r.id(), pretty(r.id()), rules.getAsString(r),
						r.valueClass() == Boolean.class ? "bool" : "int", "Game rules").lk(r.getDescriptionId()).d(ruleDefault(r))));
			}
			default -> root.addProperty("title", "?");
		}
		list.sort(Comparator.comparingInt(x -> Friendly.groupOrder(x.group))); // stable: keeps order inside groups
		JsonArray arr = new JsonArray();
		for (E x : list) {
			JsonObject o = new JsonObject();
			o.addProperty("k", x.key);
			o.addProperty("l", x.label);
			if (x.labelKey != null) o.addProperty("lk", x.labelKey);
			o.addProperty("v", x.value);
			o.addProperty("t", x.type);
			o.addProperty("g", x.group);
			if (x.def != null) o.addProperty("d", x.def);
			if (x.hint != null) o.addProperty("h", x.hint);
			if (x.options != null) {
				JsonArray opts = new JsonArray();
				for (String[] op : x.options) { JsonArray p = new JsonArray(); p.add(op[0]); p.add(op[1]); opts.add(p); }
				o.add("o", opts);
			}
			arr.add(o);
		}
		root.add("entries", arr);
		return root.toString();
	}

	private static <T> String ruleDefault(GameRule<T> r) { return r.serialize(r.defaultValue()); }

	static String num(double d) {
		if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
		String s = String.format(Locale.ROOT, "%.6f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
		return s.equals("0") || s.equals("-0") ? String.valueOf(d) : s;
	}

	/** "jump_strength" -> "Jump strength" */
	static String pretty(String id) {
		String s = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
		s = s.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').replace('.', ' ').toLowerCase(Locale.ROOT).trim();
		return s.isEmpty() ? id : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	@SuppressWarnings("unchecked")
	static double typeDefault(EntityType<?> type, Holder<Attribute> h) {
		try {
			if (DefaultAttributes.hasSupplier(type)) {
				var sup = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
				if (sup.hasAttribute(h)) return sup.getBaseValue(h);
			}
		} catch (Throwable ignored) {}
		return h.value().getDefaultValue();
	}

	private static void entityEntries(List<E> list, Entity e, boolean offerType) {
		String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		String typeName = e.getType().getDescription().getString();
		String B = Friendly.G_BASICS;
		if (e instanceof LivingEntity le) {
			list.add(new E("health", "Health", num(le.getHealth()), "num", B).d(num(le.getMaxHealth()))
					.h("Every 2 is one heart. Going above max health raises max health too."));
			list.add(new E("absorption", "Golden hearts", num(le.getAbsorptionAmount()), "num", B).d("0")
					.h("Extra yellow hearts on top of your health. Every 2 is one heart."));
		}
		list.add(new E("name", "Name tag", e.hasCustomName() ? e.getCustomName().getString() : "", "text", B).d("")
				.h("A name shown above its head. Leave empty for no name."));
		list.add(new E("glow", "Glowing outline", String.valueOf(e.hasGlowingTag()), "bool", B).d("false").h("Shows an outline you can see through walls."));
		list.add(new E("nograv", "Float (no gravity)", String.valueOf(e.isNoGravity()), "bool", B).d("false").h("Stops falling and floats in place."));
		list.add(new E("silent", "Silent", String.valueOf(e.isSilent()), "bool", B).d("false").h("Makes no sounds."));
		list.add(new E("fire", "On fire (seconds)", num(Math.max(0, e.getRemainingFireTicks()) / 20.0), "num", B).d("0").h("How many seconds it burns. 0 puts the fire out."));
		list.add(new E("frozen", "Frozen (ticks)", String.valueOf(e.getTicksFrozen()), "int", B).d("0").h("How frozen it is, like in powder snow. 140 is fully frozen."));
		if (e instanceof Mob m) {
			list.add(new E("noai", "Statue (no thinking)", String.valueOf(m.isNoAi()), "bool", B).d("false").h("It stops moving and thinking."));
			list.add(new E("persist", "Never despawn", String.valueOf(m.isPersistenceRequired()), "bool", B).h("Keeps it in the world forever, even when you go far away."));
			list.add(new E("baby", "Baby", String.valueOf(m.isBaby()), "bool", B).d("false").h("Turns it into a baby (for mobs that have babies)."));
		}
		if (e instanceof AbstractHorse horse) horseEntries(list, horse);
		if (!(e instanceof LivingEntity le)) return;

		for (Identifier id : BuiltInRegistries.ATTRIBUTE.keySet()) {
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow();
			AttributeInstance inst = le.getAttribute(h);
			if (inst == null) continue;
			Friendly.Info fi = Friendly.attribute(id.getPath());
			if (e instanceof AbstractHorse && (h.is(Attributes.JUMP_STRENGTH) || h.is(Attributes.MOVEMENT_SPEED)))
				fi = new Friendly.Info(h.is(Attributes.JUMP_STRENGTH) ? "Horse jump power" : "Horse speed",
						h.is(Attributes.JUMP_STRENGTH) ? "How high it jumps with you riding. Normal horses are 0.4 to 1." : "How fast it runs. Normal horses are 0.1 to 0.34.", Friendly.G_HORSE);
			String def = num(typeDefault(e.getType(), h));
			E row = new E("attr:" + id, fi != null ? fi.name() : pretty(id.getPath()), num(inst.getBaseValue()), "num",
					fi != null ? fi.group() : Friendly.G_OTHER).d(def).h(fi != null ? fi.hint() : "A trait added by a mod: " + id);
			if (fi == null) row.lk(h.value().getDescriptionId());
			list.add(row);
			if (offerType && !(e instanceof Player)) {
				double cur = WorldSettings.INSTANCE.typeAttributes.getOrDefault(typeId, java.util.Map.of()).getOrDefault(id.toString(), typeDefault(e.getType(), h));
				E all = new E("typeattr:" + id, "All " + typeName + ": " + (fi != null ? fi.name() : pretty(id.getPath())), num(cur), "num",
						"Every " + typeName + " (even new ones)").d(def).h("Changes every " + typeName + " in this world, including ones that spawn later.");
				list.add(all);
			}
		}
		for (Identifier id : BuiltInRegistries.MOB_EFFECT.keySet()) {
			Holder<MobEffect> h = BuiltInRegistries.MOB_EFFECT.get(id).orElseThrow();
			MobEffectInstance cur = le.getActiveEffectsMap().get(h);
			list.add(new E("effect:" + id, pretty(id.getPath()), cur == null ? "0" : String.valueOf((long) cur.getAmplifier() + 1), "int", Friendly.G_EFFECTS)
					.lk(h.value().getDescriptionId()).d("0").h("Level 1, 2, 3... (any number). 0 turns it off. Lasts forever."));
		}
	}

	private static final String[][] ARMOR = {{"none", "No armor"}, {"leather_horse_armor", "Leather armor"}, {"copper_horse_armor", "Copper armor"},
			{"iron_horse_armor", "Iron armor"}, {"golden_horse_armor", "Gold armor"}, {"diamond_horse_armor", "Diamond armor"}, {"netherite_horse_armor", "Netherite armor"}};

	private static void horseEntries(List<E> list, AbstractHorse h) {
		String G = Friendly.G_HORSE;
		list.add(new E("horse:tamed", "Tamed (yours)", String.valueOf(h.isTamed()), "bool", G).h("Tames it for you, so you can ride it right away."));
		if (h.canUseSlot(EquipmentSlot.SADDLE))
			list.add(new E("horse:saddle", "Saddle", String.valueOf(!h.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()), "bool", G).d("false").h("Puts on or takes off a saddle."));
		if (h.canUseSlot(EquipmentSlot.BODY)) {
			List<String[]> opts = new ArrayList<>();
			for (String[] a : ARMOR) if (a[0].equals("none") || BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace(a[0]))) opts.add(a);
			ItemStack body = h.getItemBySlot(EquipmentSlot.BODY);
			String cur = body.isEmpty() ? "none" : BuiltInRegistries.ITEM.getKey(body.getItem()).getPath();
			list.add(new E("horse:armor", "Armor", cur, "choice", G).d("none").o(opts.toArray(new String[0][])).h("Click to change the armor it wears."));
		}
		if (h instanceof AbstractChestedHorse ch)
			list.add(new E("horse:chest", "Carries a chest", String.valueOf(ch.hasChest()), "bool", G).d("false").h("Gives it a chest so it can carry items."));
		list.add(new E("horse:temper", "Trust", String.valueOf(h.getTemper()), "int", G).d("0").h("How much it trusts you. At " + h.getMaxTemper() + " it lets you tame it."));
	}

	private static void playerEntries(List<E> list, ServerPlayer p) {
		var a = p.getAbilities();
		boolean creative = p.isCreative(), spectator = p.isSpectator();
		String G = Friendly.G_ABIL;
		list.add(new E("ab:mayfly", "Can fly", String.valueOf(a.mayfly), "bool", G).d(String.valueOf(creative || spectator)).h("Lets you fly like in creative. Double-tap jump."));
		list.add(new E("ab:flying", "Flying right now", String.valueOf(a.flying), "bool", G).d(String.valueOf(spectator)).h("Starts or stops flying (needs Can fly)."));
		list.add(new E("ab:invulnerable", "Can't be hurt", String.valueOf(a.invulnerable), "bool", G).d(String.valueOf(creative || spectator)).h("Nothing can hurt you."));
		list.add(new E("ab:instabuild", "Instant break and free blocks", String.valueOf(a.instabuild), "bool", G).d(String.valueOf(creative)).h("Break blocks instantly and place blocks without using them up."));
		list.add(new E("ab:flyspeed", "Flying speed", num(a.getFlyingSpeed()), "num", G).d("0.05").h("How fast you fly. 0.05 is normal."));
		list.add(new E("ab:walkspeed", "Screen zoom when walking", num(a.getWalkingSpeed()), "num", G).d("0.1").h("Changes how zoomed the screen feels. Use Walking speed to really go faster."));
		list.add(new E("food", "Hunger bar", String.valueOf(p.getFoodData().getFoodLevel()), "int", G).d("20").h("20 is completely full."));
		list.add(new E("saturation", "Fullness", num(p.getFoodData().getSaturationLevel()), "num", G).d("5").h("Hidden food that keeps your hunger bar from dropping."));
		list.add(new E("xplevel", "XP level", String.valueOf(p.experienceLevel), "int", G).d("0").h("Your experience level (the green number)."));
	}

	private static void itemEntries(List<E> list, ItemStack s, MinecraftServer server) {
		ItemStack proto = new ItemStack(s.getItem());
		String G = "This item";
		list.add(new E("item:count", "How many", String.valueOf(s.getCount()), "int", G).d("1").h("How many are in this stack. Any amount works."));
		list.add(new E("item:name", "Name", s.has(DataComponents.CUSTOM_NAME) ? s.getHoverName().getString() : "", "text", G).d("").h("Give it your own name. Leave empty for its normal name."));
		list.add(new E("item:maxstack", "Max stack size", String.valueOf(s.getMaxStackSize()), "int", G).d(String.valueOf(proto.getMaxStackSize())).h("How many fit in one slot. Normally 64."));
		list.add(new E("item:maxdamage", "Durability", String.valueOf(s.getOrDefault(DataComponents.MAX_DAMAGE, 0)), "int", G)
				.d(String.valueOf(proto.getOrDefault(DataComponents.MAX_DAMAGE, 0))).h("How many uses before it breaks. 0 means it never wears out."));
		list.add(new E("item:damage", "Wear (uses taken)", String.valueOf(s.getDamageValue()), "int", G).d("0").h("How worn out it is. 0 is brand new."));
		list.add(new E("item:unbreakable", "Unbreakable", String.valueOf(s.has(DataComponents.UNBREAKABLE)), "bool", G).d("false").h("Never wears out or breaks."));
		String glint = !s.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) ? "auto" : s.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) ? "on" : "off";
		list.add(new E("item:glint", "Shiny glow", glint, "choice", G).d("auto").o(new String[][]{{"auto", "Normal"}, {"on", "Always shiny"}, {"off", "Never shiny"}})
				.h("The purple shimmer enchanted items have."));

		Registry<Enchantment> ench = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var cur = EnchantmentHelper.getEnchantmentsForCrafting(s);
		for (Identifier id : ench.keySet()) {
			Holder<Enchantment> h = ench.get(id).orElseThrow();
			String lk = h.value().description().getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
			E row = new E("ench:" + id, h.value().description().getString(), String.valueOf(cur.getLevel(h)), "int", "Enchantments (0 = none)")
					.d("0").h("Any level, on any item: 1, 10, 1000, even 2,147,483,647.");
			if (lk != null) row.lk(lk);
			list.add(row);
		}
		ItemAttributeModifiers mods = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		for (Identifier id : BuiltInRegistries.ATTRIBUTE.keySet()) {
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow();
			Identifier mid = modId(id);
			double amount = 0;
			for (var entry : mods.modifiers()) if (entry.modifier().is(mid)) amount = entry.modifier().amount();
			Friendly.Info fi = Friendly.attribute(id.getPath());
			E row = new E("itemattr:" + id, "Gives " + (fi != null ? fi.name() : pretty(id.getPath())), num(amount), "num", "Powers while holding or wearing it")
					.d("0").h("Added to you while you hold or wear this item. 0 = nothing.");
			if (fi == null) row.lk(h.value().getDescriptionId());
			list.add(row);
		}
	}

	private static void worldEntries(List<E> list, MinecraftServer server) {
		WorldSettings w = WorldSettings.INSTANCE, n = new WorldSettings();
		String G = "World";
		list.add(new E("w:sizeAffectsMovement", "Movement follows size", String.valueOf(w.sizeAffectsMovement), "bool", G).d(String.valueOf(n.sizeAffectsMovement))
				.h("Big things walk faster, jump higher and reach farther. Tiny things the opposite."));
		list.add(new E("w:explosionSize", "Explosion size", num(w.explosionSize), "num", G).d(num(n.explosionSize)).h("1 is normal. 10 makes huge explosions, 0.1 makes tiny pops."));
		list.add(new E("w:explosionFire", "Explosion fire", String.valueOf(w.explosionFire), "choice", G).d("0")
				.o(new String[][]{{"0", "Normal"}, {"1", "Always makes fire"}, {"2", "Never makes fire"}}).h("Whether explosions set things on fire."));
		list.add(new E("w:damageToPlayers", "Damage players take", num(w.damageToPlayers), "num", G).d("1").h("1 is normal. 0 means players can't be hurt. 2 is double."));
		list.add(new E("w:damageToMobs", "Damage mobs take", num(w.damageToMobs), "num", G).d("1").h("1 is normal. 0.5 makes mobs twice as tough."));
		list.add(new E("w:damageByPlayers", "Damage players deal", num(w.damageByPlayers), "num", G).d("1").h("1 is normal. 10 makes every hit ten times stronger."));
		list.add(new E("w:durabilityWear", "Tool wear speed", num(w.durabilityWear), "num", G).d("1").h("1 is normal. 0 means tools and armor never break."));
		list.add(new E("w:xpMultiplier", "XP multiplier", num(w.xpMultiplier), "num", G).d("1").h("1 is normal. 10 gives ten times the XP."));
		list.add(new E("w:hungerMultiplier", "Hunger speed", num(w.hungerMultiplier), "num", G).d("1").h("1 is normal. 0 means you never get hungry."));
		list.add(new E("w:mobDropMultiplier", "Mob drops", num(w.mobDropMultiplier), "num", G).d("1").h("1 is normal. 3 gives triple loot. Any amount works."));
		list.add(new E("w:gameSpeed", "Game speed", num(w.gameSpeed), "num", G).d("20").h("20 is normal. 10 is slow motion, 40 is double speed."));
		boolean thunder = server.overworld().isThundering(), rain = server.overworld().isRaining();
		list.add(new E("cmd:weather", "Weather", thunder ? "thunder" : rain ? "rain" : "clear", "choice", G).d("clear")
				.o(new String[][]{{"clear", "Sunny"}, {"rain", "Rain"}, {"thunder", "Thunderstorm"}}).h("Click to change the weather."));
		list.add(new E("cmd:time", "Time of day", "", "choice", G)
				.o(new String[][]{{"1000", "Morning"}, {"6000", "Noon"}, {"12000", "Sunset"}, {"18000", "Midnight"}}).h("Click to change the time."));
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
			if (e == null) return "That mob is gone";
			if (key.startsWith("ab:") || key.equals("food") || key.equals("saturation") || key.equals("xplevel")) return playerValue(player, key, value);
			if (key.startsWith("horse:")) return e instanceof AbstractHorse h ? horse(player, h, key.substring(6), value) : "That isn't a horse";
			return entity(player, e, key, value, server);
		} catch (NumberFormatException ex) {
			return "That needs a number, like 5 or 0.5 (you typed \"" + value + "\")";
		} catch (Throwable t) {
			Editable.LOG.warn("Edit {}={} failed", key, value, t);
			return "Couldn't change that: " + t.getMessage();
		}
	}

	/** Any number, written any way: "2,000,000", "1_000", " 5 ", "max", "min", "1e9". */
	static double d(String v) {
		String s = v.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "").replace(" ", "");
		if (s.equals("max")) return Integer.MAX_VALUE;
		if (s.equals("min")) return Integer.MIN_VALUE;
		double x = Double.parseDouble(s);
		if (Double.isNaN(x)) throw new NumberFormatException(v);
		return x;
	}

	static int i(String v) { double x = d(v); return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(x))); }

	static boolean b(String v) { return v.trim().equalsIgnoreCase("true") || v.trim().equals("1") || v.trim().equalsIgnoreCase("on"); }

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
			case "gameSpeed" -> {
				double s = d(v);
				if (s <= 0) return "Game speed has to be more than 0 (0 would freeze the game forever)";
				w.gameSpeed = s;
				server.tickRateManager().setTickRate((float) s);
			}
			case "sizeAffectsMovement" -> {
				w.sizeAffectsMovement = b(v);
				for (var level : server.getAllLevels())
					for (Entity e : level.getAllEntities()) if (e instanceof LivingEntity le) SizeFollow.update(le);
			}
			default -> { return "Unknown world setting"; }
		}
		WorldSettings.save();
		return null;
	}

	private static String rule(String id, String v, MinecraftServer server) {
		GameRules rules = server.getGameRules();
		for (GameRule<?> r : rules.availableRules().toList()) {
			if (sameRule(r, id)) return setRule(rules, r, v, server) ? null : "That value doesn't work for this rule";
		}
		return "Unknown game rule";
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
		String s = v.trim();
		if (rule.valueClass() == Integer.class) s = String.valueOf(i(s));
		var parsed = rule.deserialize(s).result();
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
		server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(LevelBasedPermissionSet.OWNER).withSuppressedOutput(), cmd);
		return null;
	}

	private static String playerValue(ServerPlayer p, String k, String v) {
		var a = p.getAbilities();
		switch (k) {
			case "ab:mayfly" -> { a.mayfly = b(v); if (!a.mayfly) a.flying = false; }
			case "ab:flying" -> { a.flying = b(v); if (a.flying) a.mayfly = true; }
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

	private static String horse(ServerPlayer player, AbstractHorse h, String k, String v) {
		switch (k) {
			case "tamed" -> { h.setTamed(b(v)); if (b(v)) h.setOwner(player); }
			case "saddle" -> h.setItemSlot(EquipmentSlot.SADDLE, b(v) ? new ItemStack(Items.SADDLE) : ItemStack.EMPTY);
			case "armor" -> {
				String id = v.trim();
				if (id.equals("none")) h.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
				else {
					Item item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(id)).orElse(null);
					if (item == null) return "Unknown armor";
					h.setItemSlot(EquipmentSlot.BODY, new ItemStack(item));
				}
			}
			case "chest" -> { if (h instanceof AbstractChestedHorse ch) ch.setChest(b(v)); else return "This one can't carry a chest"; }
			case "temper" -> h.setTemper(i(v));
			default -> { return "Unknown horse setting"; }
		}
		return null;
	}

	private static String entity(ServerPlayer player, Entity e, String k, String v, MinecraftServer server) {
		if (k.startsWith("attr:") || k.startsWith("typeattr:")) {
			boolean all = k.startsWith("typeattr:");
			Identifier id = Identifier.parse(k.substring(all ? 9 : 5));
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
			if (h == null) return "Unknown trait";
			double val = d(v);
			if (all) {
				String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
				var rules = WorldSettings.INSTANCE.typeAttributes.computeIfAbsent(typeId, t -> new java.util.LinkedHashMap<>());
				if (val == typeDefault(e.getType(), h)) rules.remove(id.toString()); else rules.put(id.toString(), val);
				if (rules.isEmpty()) WorldSettings.INSTANCE.typeAttributes.remove(typeId);
				WorldSettings.save();
				// apply now to every loaded mob of this type (the rest get it when they load)
				for (var level : server.getAllLevels())
					for (Entity x : level.getAllEntities()) if (x.getType() == e.getType() && x instanceof LivingEntity le) TypeRules.setBase(le, h, val);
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
			else { le.removeEffect(h); le.addEffect(new MobEffectInstance(h, -1, level - 1)); } // -1 = forever
			return null;
		}
		switch (k) {
			case "health" -> {
				if (!(e instanceof LivingEntity le)) return "Only living things have health";
				float hp = (float) d(v);
				if (hp > le.getMaxHealth()) { // no health cap: raise max health to fit
					AttributeInstance max = le.getAttribute(Attributes.MAX_HEALTH);
					if (max != null) max.setBaseValue(max.getBaseValue() + (hp - le.getMaxHealth()));
				}
				le.setHealth(hp);
			}
			case "absorption" -> {
				if (!(e instanceof LivingEntity le)) return "Only living things have hearts";
				float amt = (float) d(v);
				AttributeInstance max = le.getAttribute(Attributes.MAX_ABSORPTION);
				if (max != null && amt > max.getValue()) max.setBaseValue(max.getBaseValue() + (amt - max.getValue()));
				le.setAbsorptionAmount(amt);
			}
			case "name" -> { if (v.isBlank()) { e.setCustomName(null); e.setCustomNameVisible(false); } else { e.setCustomName(Component.literal(v)); e.setCustomNameVisible(true); } }
			case "glow" -> e.setGlowingTag(b(v));
			case "nograv" -> e.setNoGravity(b(v));
			case "silent" -> e.setSilent(b(v));
			case "fire" -> { double s = d(v); if (s <= 0) e.clearFire(); else e.igniteForSeconds((float) s); }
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
			int level = Math.max(0, i(v));
			EnchantmentHelper.updateEnchantments(s, m -> m.set(h, level));
			return null;
		}
		if (k.startsWith("itemattr:")) {
			Identifier id = Identifier.parse(k.substring(9));
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
			if (h == null) return "Unknown trait";
			Identifier mid = modId(id);
			ItemAttributeModifiers cur = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			var kept = new ArrayList<ItemAttributeModifiers.Entry>();
			for (var entry : cur.modifiers()) if (!entry.modifier().is(mid)) kept.add(entry);
			ItemAttributeModifiers next = new ItemAttributeModifiers(kept);
			double amount = d(v);
			if (amount != 0) next = next.withModifierAdded(h, new AttributeModifier(mid, amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY);
			s.set(DataComponents.ATTRIBUTE_MODIFIERS, next);
			return null;
		}
		switch (k) {
			case "item:count" -> {
				int n = Math.max(1, i(v));
				if (n > s.getMaxStackSize()) s.set(DataComponents.MAX_STACK_SIZE, n); // so the whole stack fits in one slot
				s.setCount(n);
			}
			case "item:name" -> { if (v.isBlank()) s.remove(DataComponents.CUSTOM_NAME); else s.set(DataComponents.CUSTOM_NAME, Component.literal(v)); }
			case "item:maxstack" -> s.set(DataComponents.MAX_STACK_SIZE, Math.max(1, i(v)));
			case "item:maxdamage" -> {
				int n = i(v);
				if (n <= 0) { s.remove(DataComponents.MAX_DAMAGE); s.remove(DataComponents.DAMAGE); }
				else s.set(DataComponents.MAX_DAMAGE, n);
			}
			case "item:damage" -> s.setDamageValue(Math.max(0, i(v)));
			case "item:unbreakable" -> { if (b(v)) s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE); else s.remove(DataComponents.UNBREAKABLE); }
			case "item:glint" -> {
				String g = v.trim().toLowerCase(Locale.ROOT);
				if (g.equals("on") || g.equals("true")) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				else if (g.equals("off") || g.equals("false")) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
				else s.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
			}
			default -> { return "Unknown item setting"; }
		}
		return null;
	}
}

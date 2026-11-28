package dev.editable.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.editable.WorldSettings;
import dev.editable.client.EditableClient;
import dev.editable.client.EditorScreen;
import dev.editable.net.EditPayloads;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.ArrayList;
import java.util.List;

/** Boots the real 26.3 client, presses the edit key, and makes real edits through the editor's packets. */
public class EditableClientTest implements FabricClientGameTest {
	private final List<String> failures = new ArrayList<>();

	private void check(String what, boolean ok) {
		System.out.println("[Editable test] " + (ok ? "PASS " : "FAIL ") + what);
		if (!ok) failures.add(what);
	}

	private void apply(ClientGameTestContext c, int id, String tab, String key, String value) {
		c.runOnClient(mc -> ClientPlayNetworking.send(new EditPayloads.Apply(id, tab, key, value)));
		c.waitTicks(5);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			MixinEnvironment.getCurrentEnvironment().audit();
			System.out.println("[Editable test] mixin audit passed");

			// 1. the edit key opens the editor, even when another key binding uses the same key
			context.runOnClient(mc -> {
				mc.options.keyInventory.setKey(InputConstants.getKey("key.keyboard.grave.accent"));
				KeyMapping.resetMapping();
			});
			context.getInput().pressKey(EditableClient.EDIT_KEY);
			context.waitTicks(10);
			String screen = context.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
			check("edit key opens the editor and beats the inventory key on the same key (screen=" + screen + ")", screen.equals("EditorScreen"));
			context.takeScreenshot("editable_you_tab");
			context.setScreen(() -> null);

			// 2. you: size x3, max health 2000 (above vanilla's 1024 limit), speed; movement follows size
			apply(context, -1, "you", "attr:minecraft:scale", "3");
			apply(context, -1, "you", "attr:minecraft:max_health", "2000");
			apply(context, -1, "you", "attr:minecraft:movement_speed", "0.5");
			apply(context, -1, "you", "ab:mayfly", "true");
			double[] you = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return new double[]{p.getAttributeValue(Attributes.SCALE), p.getAttributeValue(Attributes.MAX_HEALTH),
						p.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue(), p.getAbilities().mayfly ? 1 : 0,
						p.getAttributeValue(Attributes.MOVEMENT_SPEED), p.getAttributeValue(Attributes.JUMP_STRENGTH)};
			});
			check("player scale = 3 (got " + you[0] + ")", Math.abs(you[0] - 3) < 1e-6);
			check("player max health = 2000, past vanilla cap (got " + you[1] + ")", Math.abs(you[1] - 2000) < 1e-6);
			check("player walking speed setting = 0.5 (got " + you[2] + ")", Math.abs(you[2] - 0.5) < 1e-6);
			check("player can fly", you[3] == 1);
			check("movement follows size: speed 0.5 x size 3 = 1.5 (got " + you[4] + ")", Math.abs(you[4] - 1.5) < 1e-6);
			check("movement follows size: jump 0.42 x 3 = 1.26 (got " + you[5] + ")", Math.abs(you[5] - 1.26) < 1e-6);

			// 2b. no limits, big or small
			apply(context, -1, "you", "health", "5,000,000");
			apply(context, -1, "you", "effect:minecraft:speed", "1000");
			apply(context, -1, "you", "attr:minecraft:gravity", "-0.01");
			double[] lim = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				var fx = p.getEffect(net.minecraft.world.effect.MobEffects.SPEED);
				return new double[]{p.getHealth(), p.getMaxHealth(), fx == null ? -1 : fx.getAmplifier() + 1, p.getAttribute(Attributes.GRAVITY).getBaseValue()};
			});
			check("health 5,000,000 (raises max health to fit) (got " + lim[0] + " / " + lim[1] + ")", lim[0] == 5_000_000 && lim[1] >= 5_000_000);
			check("speed effect level 1000, past the 255 byte limit (got " + lim[2] + ")", lim[2] == 1000);
			check("negative gravity kept (got " + lim[3] + ")", lim[3] == -0.01);
			context.waitTicks(10);
			int clientAmp = context.computeOnClient(mc -> { var fx = mc.player.getEffect(net.minecraft.world.effect.MobEffects.SPEED); return fx == null ? -1 : fx.getAmplifier() + 1; });
			check("client sees speed level 1000 too (got " + clientAmp + ")", clientAmp == 1000);
			context.takeScreenshot("editable_big_health_bar");
			apply(context, -1, "you", "attr:minecraft:gravity", "0.08");
			apply(context, -1, "you", "effect:minecraft:speed", "0");

			// 2c. mining power works with a bare hand
			float[] mine = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return new float[]{p.getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState())};
			});
			apply(context, -1, "you", "attr:minecraft:mining_efficiency", "50");
			float mine2 = sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
			check("mining power speeds up bare-hand mining (" + mine[0] + " -> " + mine2 + ")", mine2 > mine[0] * 10);

			// 3. a zombie, and every zombie
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~4 ~ ~ {NoAI:1b}");
			context.waitTicks(20);
			int zid = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), e -> e.getType() == EntityTypes.ZOMBIE).get(0).getId();
			});
			apply(context, zid, "target", "typeattr:minecraft:scale", "4");
			apply(context, zid, "target", "attr:minecraft:attack_damage", "100");
			apply(context, zid, "target", "glow", "true");
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~-4 ~ ~ {NoAI:1b}");
			context.waitTicks(20);
			double[] z = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				var zs = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), e -> e.getType() == EntityTypes.ZOMBIE);
				double minScale = 99; for (var e : zs) minScale = Math.min(minScale, e.getAttributeValue(Attributes.SCALE));
				var first = p.level().getEntity(zid);
				return new double[]{zs.size(), minScale, ((LivingEntity) first).getAttributeValue(Attributes.ATTACK_DAMAGE), first.hasGlowingTag() ? 1 : 0};
			});
			check("two zombies exist (got " + z[0] + ")", z[0] == 2);
			check("EVERY zombie (incl. one spawned later) is size 4 (smallest " + z[1] + ")", Math.abs(z[1] - 4) < 1e-6);
			check("zombie attack damage 100 (got " + z[2] + ")", Math.abs(z[2] - 100) < 1e-6);
			check("zombie glowing", z[3] == 1);
			context.setScreen(() -> new EditorScreen(zid, "target"));
			context.runOnClient(mc -> ClientPlayNetworking.send(new EditPayloads.Request(zid, "target")));
			context.waitTicks(15);
			context.takeScreenshot("editable_ui_target");
			context.setScreen(() -> null);
			apply(context, zid, "target", "typeattr:minecraft:scale", "1"); // reset button value for "every zombie"
			boolean ruleGone = sp.getServer().computeOnServer(s -> !WorldSettings.INSTANCE.typeAttributes.getOrDefault("minecraft:zombie", java.util.Map.of()).containsKey("minecraft:scale"));
			check("reset to normal removes the every-zombie size rule", ruleGone);

			// 3b. horse
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:horse ~ ~ ~6 {NoAI:1b}");
			context.waitTicks(20);
			int hid = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), e -> e.getType() == EntityTypes.HORSE).get(0).getId();
			});
			apply(context, hid, "target", "horse:tamed", "true");
			apply(context, hid, "target", "horse:saddle", "true");
			apply(context, hid, "target", "horse:armor", "diamond_horse_armor");
			apply(context, hid, "target", "attr:minecraft:jump_strength", "5");
			String horse = sp.getServer().computeOnServer(s -> {
				var h = (net.minecraft.world.entity.animal.equine.AbstractHorse) s.getPlayerList().getPlayers().get(0).level().getEntity(hid);
				return h.isTamed() + "|" + !h.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.SADDLE).isEmpty() + "|"
						+ h.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY).getItem() + "|" + h.getAttributeValue(Attributes.JUMP_STRENGTH);
			});
			check("horse tamed, saddled, diamond armor, jump 5 (" + horse + ")", horse.equals("true|true|minecraft:diamond_horse_armor|5.0"));

			// 3c. mob drops x1000 with no cap: a sheep always drops wool
			apply(context, -1, "world", "w:mobDropMultiplier", "1000");
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:sheep ~ ~ ~-6 {NoAI:1b}");
			context.waitTicks(10);
			sp.getServer().runCommand("kill @e[type=minecraft:sheep]");
			context.waitTicks(10);
			int wool = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				int n = 0;
				for (var ie : p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(32)))
					if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(ie.getItem().getItem()).getPath().endsWith("_wool")) n += ie.getItem().getCount();
				return n;
			});
			check("mob drops x1000: sheep dropped " + wool + " wool", wool >= 1000);
			apply(context, -1, "world", "w:mobDropMultiplier", "1");
			sp.getServer().runCommand("kill @e[type=minecraft:item]");

			// 4. held item: no limits on enchantments, stack size or count
			sp.getServer().runCommand("give @p minecraft:diamond_sword");
			context.waitTicks(10);
			apply(context, -1, "item", "ench:minecraft:sharpness", "max");
			apply(context, -1, "item", "ench:minecraft:unbreaking", "1000000");
			apply(context, -1, "item", "item:maxdamage", "999999");
			apply(context, -1, "item", "item:name", "Test Blade");
			apply(context, -1, "item", "item:count", "64");
			apply(context, -1, "item", "itemattr:minecraft:scale", "1");
			String item = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				ItemStack st = p.getMainHandItem();
				var reg = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				var sharp = reg.get(Identifier.withDefaultNamespace("sharpness")).orElseThrow();
				var unb = reg.get(Identifier.withDefaultNamespace("unbreaking")).orElseThrow();
				return EnchantmentHelper.getItemEnchantmentLevel(sharp, st) + "|" + EnchantmentHelper.getItemEnchantmentLevel(unb, st) + "|" + st.getMaxDamage() + "|" + st.getHoverName().getString() + "|" + st.getCount();
			});
			check("sword: Sharpness 2147483647, Unbreaking 1000000, durability 999999, name, 64 swords (" + item + ")", item.equals("2147483647|1000000|999999|Test Blade|64"));
			context.waitTicks(10);
			String clientItem = context.computeOnClient(mc -> mc.player.getMainHandItem().getCount() + "|" + mc.player.getMainHandItem().getHoverName().getString());
			check("client got the edited sword (" + clientItem + ")", clientItem.equals("64|Test Blade"));
			String tooltip = context.computeOnClient(mc -> net.minecraft.world.item.enchantment.Enchantment.getFullname(
					mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Identifier.withDefaultNamespace("sharpness")).orElseThrow(), 300).getString());
			check("big levels show as numbers (" + tooltip + ")", tooltip.contains("300"));
			sp.getServer().runCommand("give @p minecraft:diamond 1");
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
			sp.getServer().runCommand("item replace entity @p hotbar.1 with minecraft:diamond 1");
			context.waitTicks(10);
			apply(context, -1, "item", "item:count", "5000000");
			int diamonds = sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().getItem(1).getCount());
			check("5,000,000 diamonds in one slot (got " + diamonds + ")", diamonds == 5_000_000);
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			context.waitTicks(5);

			// 5. world: explosions x5, choices, gamerule
			apply(context, -1, "world", "w:explosionSize", "5");
			apply(context, -1, "world", "w:xpMultiplier", "10");
			apply(context, -1, "world", "w:explosionFire", "1");
			apply(context, -1, "world", "cmd:weather", "thunder");
			apply(context, -1, "rules", "rule:minecraft:keep_inventory", "true");
			apply(context, -1, "rules", "rule:minecraft:immediate_respawn", "true");
			context.waitTicks(40); // rain fades in
			String world = sp.getServer().computeOnServer(s -> WorldSettings.INSTANCE.explosionSize + "|" + WorldSettings.INSTANCE.xpMultiplier + "|"
					+ WorldSettings.INSTANCE.explosionFire + "|" + s.overworld().isRaining() + "|" + s.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY));
			check("world settings, choices and gamerule (" + world + ")", world.equals("5.0|10.0|1|true|true"));

			// 5b. edits survive death
			sp.getServer().runCommand("kill @p");
			context.waitTicks(40);
			double[] after = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return new double[]{p.getAttribute(Attributes.SCALE).getBaseValue(), p.getMaxHealth(), p.getHealth(), p.isAlive() ? 1 : 0,
						p.getAttributeValue(Attributes.MOVEMENT_SPEED), p.getAttributeValue(Attributes.SCALE)};
			});
			check("after dying: still size 3, max health " + after[1] + ", full health " + after[2] + ", speed " + after[4] + " (= 0.5 x size " + after[5] + ")",
					after[3] == 1 && Math.abs(after[0] - 3) < 1e-6 && after[1] >= 5_000_000 && after[2] == after[1] && Math.abs(after[4] - 0.5 * after[5]) < 1e-6);

			// 5c. a huge player doesn't lag the game
			context.waitTicks(100);
			long base = sp.getServer().computeOnServer(s -> s.getAverageTickTimeNanos());
			apply(context, -1, "you", "attr:minecraft:scale", "200");
			context.waitTicks(100);
			for (int t = 0; t < 200; t++) { context.runOnClient(mc -> mc.player.setDeltaMovement(1.0, mc.player.getDeltaMovement().y, 0.5)); context.waitTick(); } // walk around
			long nanos = sp.getServer().computeOnServer(s -> s.getAverageTickTimeNanos());
			int fps = context.computeOnClient(mc -> mc.getFps());
			check("size 200 while walking: server tick " + nanos / 1_000_000.0 + " ms (normal size: " + base / 1_000_000.0 + " ms), client " + fps + " fps",
					nanos < Math.max(50_000_000L, base * 3));
			context.takeScreenshot("editable_size_200");
			apply(context, -1, "you", "attr:minecraft:scale", "3");
			context.waitTicks(20);

			// 6. every tab opens and fills with entries (a fresh zombie, since the giant walked far away)
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~3 ~ ~ {NoAI:1b}");
			context.waitTicks(20);
			int zid2 = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), e -> e.getType() == EntityTypes.ZOMBIE).get(0).getId();
			});
			for (String tab : new String[]{"target", "you", "item", "world", "rules"}) {
				final int id = tab.equals("target") ? zid2 : -1;
				context.setScreen(() -> new EditorScreen(id, tab));
				context.runOnClient(mc -> ClientPlayNetworking.send(new EditPayloads.Request(id, tab)));
				context.waitTicks(15);
				int n = context.computeOnClient(mc -> EditorScreen.lastEntryCount);
				check("tab " + tab + " lists " + n + " editable things", n > 0);
				context.takeScreenshot("editable_tab_" + tab);
			}
			context.setScreen(() -> null);
			save = sp.getWorldSave();
		}
		// 7. everything is still there after saving and reopening the world
		try (TestSingleplayerContext sp = save.open()) {
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			String back = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				var sharp = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Identifier.withDefaultNamespace("sharpness")).orElseThrow();
				return p.getAttribute(Attributes.SCALE).getBaseValue() + "|" + (p.getMaxHealth() >= 5_000_000) + "|" + p.getInventory().getItem(1).getCount() + "|"
						+ EnchantmentHelper.getItemEnchantmentLevel(sharp, p.getInventory().getItem(0)) + "|" + p.getInventory().getItem(0).getCount() + "|" + WorldSettings.INSTANCE.explosionSize;
			});
			check("after save + reopen: size, health, 5,000,000 diamonds, Sharpness max, 64 swords, explosions (" + back + ")",
					back.equals("3.0|true|5000000|2147483647|64|5.0"));
		}
		if (!failures.isEmpty()) throw new AssertionError("Editable checks failed: " + failures);
		System.out.println("[Editable test] ALL CHECKS PASSED");
	}
}

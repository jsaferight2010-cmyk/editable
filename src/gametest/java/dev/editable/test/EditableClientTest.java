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

			// 2. you: size x3, max health 2000 (above vanilla's 1024 limit), speed
			apply(context, -1, "you", "attr:minecraft:scale", "3");
			apply(context, -1, "you", "attr:minecraft:max_health", "2000");
			apply(context, -1, "you", "attr:minecraft:movement_speed", "0.5");
			apply(context, -1, "you", "ab:mayfly", "true");
			double[] you = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return new double[]{p.getAttributeValue(Attributes.SCALE), p.getAttributeValue(Attributes.MAX_HEALTH),
						p.getAttributeValue(Attributes.MOVEMENT_SPEED), p.getAbilities().mayfly ? 1 : 0};
			});
			check("player scale = 3 (got " + you[0] + ")", Math.abs(you[0] - 3) < 1e-6);
			check("player max health = 2000, past vanilla cap (got " + you[1] + ")", Math.abs(you[1] - 2000) < 1e-6);
			check("player speed = 0.5 (got " + you[2] + ")", Math.abs(you[2] - 0.5) < 1e-6);
			check("player can fly", you[3] == 1);

			// 3. a zombie, and every zombie
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~4 ~ ~ {NoAI:1b}");
			context.waitTicks(20);
			int zid = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), e -> e.getType() == EntityTypes.ZOMBIE).get(0).getId();
			});
			apply(context, zid, "target", "typeattr:minecraft:scale", "4");
			apply(context, zid, "target", "attr:minecraft:attack_damage", "100");
			apply(context, zid, "target", "glow", "true");
			sp.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~-4 ~ ~ {NoAI:1b}");
			context.waitTicks(20);
			double[] z = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				var zs = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), e -> e.getType() == EntityTypes.ZOMBIE);
				double minScale = 99; for (var e : zs) minScale = Math.min(minScale, e.getAttributeValue(Attributes.SCALE));
				var first = p.level().getEntity(zid);
				return new double[]{zs.size(), minScale, ((LivingEntity) first).getAttributeValue(Attributes.ATTACK_DAMAGE), first.hasGlowingTag() ? 1 : 0};
			});
			check("two zombies exist (got " + z[0] + ")", z[0] == 2);
			check("EVERY zombie (incl. one spawned later) is size 4 (smallest " + z[1] + ")", Math.abs(z[1] - 4) < 1e-6);
			check("zombie attack damage 100 (got " + z[2] + ")", Math.abs(z[2] - 100) < 1e-6);
			check("zombie glowing", z[3] == 1);

			// 4. held item: sharpness 255, durability 999999, name
			sp.getServer().runCommand("give @p minecraft:diamond_sword");
			context.waitTicks(10);
			apply(context, -1, "item", "ench:minecraft:sharpness", "255");
			apply(context, -1, "item", "item:maxdamage", "999999");
			apply(context, -1, "item", "item:name", "Test Blade");
			apply(context, -1, "item", "itemattr:minecraft:scale", "1");
			String item = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				ItemStack st = p.getMainHandItem();
				var sharp = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Identifier.withDefaultNamespace("sharpness")).orElseThrow();
				return st.getItem() + "|" + EnchantmentHelper.getItemEnchantmentLevel(sharp, st) + "|" + st.getMaxDamage() + "|" + st.getHoverName().getString();
			});
			check("held item edited (" + item + ")", item.endsWith("|255|999999|Test Blade"));

			// 5. world: explosions x5, gamerule, game speed
			apply(context, -1, "world", "w:explosionSize", "5");
			apply(context, -1, "world", "w:xpMultiplier", "10");
			apply(context, -1, "rules", "rule:minecraft:keep_inventory", "true");
			String world = sp.getServer().computeOnServer(s -> WorldSettings.INSTANCE.explosionSize + "|" + WorldSettings.INSTANCE.xpMultiplier + "|"
					+ s.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY));
			check("world settings + gamerule (" + world + ")", world.equals("5.0|10.0|true"));

			// 6. every tab opens and fills with entries
			for (String tab : new String[]{"target", "you", "item", "world", "rules"}) {
				final int id = tab.equals("target") ? zid : -1;
				context.setScreen(() -> new EditorScreen(id, tab));
				context.runOnClient(mc -> ClientPlayNetworking.send(new EditPayloads.Request(id, tab)));
				context.waitTicks(15);
				int n = context.computeOnClient(mc -> EditorScreen.lastEntryCount);
				check("tab " + tab + " lists " + n + " editable things", n > 0);
				context.takeScreenshot("editable_tab_" + tab);
			}
			context.setScreen(() -> null);
		}
		if (!failures.isEmpty()) throw new AssertionError("Editable checks failed: " + failures);
		System.out.println("[Editable test] ALL CHECKS PASSED");
	}
}

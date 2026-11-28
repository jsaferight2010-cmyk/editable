package dev.editable;

import java.util.HashMap;
import java.util.Map;

/** Plain-English names, hints and groups for traits, so the editor makes sense to anyone. */
public final class Friendly {
	public record Info(String name, String hint, String group) {}

	public static final String G_BASICS = "Health and basics", G_MOVE = "Size and movement", G_DEFENSE = "Toughness",
			G_FIGHT = "Fighting", G_MINE = "Mining and reach", G_OTHER = "Other traits", G_HORSE = "Horse",
			G_EFFECTS = "Potion effects (0 = off)", G_ABIL = "Powers";

	private static final Map<String, Info> ATTR = new HashMap<>();
	private static void a(String id, String name, String hint, String group) { ATTR.put(id, new Info(name, hint, group)); }

	static {
		a("scale", "Size", "1 is normal. 2 is twice as big, 0.5 is half size.", G_MOVE);
		a("movement_speed", "Walking speed", "How fast you walk. Bigger is faster.", G_MOVE);
		a("jump_strength", "Jump power", "How high you jump. Bigger jumps higher.", G_MOVE);
		a("gravity", "Gravity", "How hard you fall. 0 floats, negative falls up!", G_MOVE);
		a("step_height", "Step-up height", "How tall a step you walk up without jumping.", G_MOVE);
		a("safe_fall_distance", "Safe fall height", "How many blocks you can fall without getting hurt.", G_MOVE);
		a("fall_damage_multiplier", "Fall damage", "1 is normal. 0 means falling never hurts.", G_MOVE);
		a("sneaking_speed", "Sneaking speed", "How fast you move while sneaking.", G_MOVE);
		a("water_movement_efficiency", "Swimming ease", "How easily you move in water. 1 is like on land.", G_MOVE);
		a("movement_efficiency", "Speed on slow blocks", "How well you move on soul sand, honey and other slow blocks.", G_MOVE);
		a("flying_speed", "Flying speed", "How fast flying mobs (like bees and parrots) fly.", G_MOVE);
		a("friction", "Slipperiness", "How much you slide when you stop.", G_MOVE);
		a("air_drag", "Air drag", "How quickly you slow down in the air.", G_MOVE);
		a("bounciness", "Bounciness", "How much you bounce when you land.", G_MOVE);
		a("max_health", "Max health", "Every 2 is one heart. 20 is 10 hearts.", G_DEFENSE);
		a("max_absorption", "Max golden hearts", "How many extra golden hearts you can have.", G_DEFENSE);
		a("armor", "Armor", "Protection from hits. 20 is full diamond armor.", G_DEFENSE);
		a("armor_toughness", "Armor strength", "Makes armor work better against big hits.", G_DEFENSE);
		a("knockback_resistance", "Knockback resistance", "1 means nothing can push you back.", G_DEFENSE);
		a("explosion_knockback_resistance", "Explosion push resistance", "1 means explosions can't throw you.", G_DEFENSE);
		a("oxygen_bonus", "Breath underwater", "Bigger lets you hold your breath longer.", G_DEFENSE);
		a("burning_time", "Time on fire", "How long fire keeps burning you. 0 puts it out at once.", G_DEFENSE);
		a("attack_damage", "Hit damage", "How much each hit hurts. 2 is one heart.", G_FIGHT);
		a("attack_speed", "Attack speed", "How fast you can swing and hit again.", G_FIGHT);
		a("attack_knockback", "Hit knockback", "How far your hits push things away.", G_FIGHT);
		a("sweeping_damage_ratio", "Sweep attack damage", "How much a sword sweep hurts mobs nearby.", G_FIGHT);
		a("block_interaction_range", "Block reach", "How far away you can break and place blocks.", G_MINE);
		a("entity_interaction_range", "Hit reach", "How far away you can hit mobs.", G_MINE);
		a("block_break_speed", "Mining speed", "Multiplies how fast you break blocks. 2 is twice as fast.", G_MINE);
		a("mining_efficiency", "Mining power", "Adds mining speed with any tool, even your hand.", G_MINE);
		a("submerged_mining_speed", "Mining speed underwater", "1 means you mine as fast underwater as on land.", G_MINE);
		a("luck", "Luck", "Better fishing and chest loot.", G_OTHER);
		a("follow_range", "How far it sees you", "How many blocks away a mob can notice you.", G_OTHER);
		a("tempt_range", "Food lure range", "How far away animals follow food you hold.", G_OTHER);
		a("spawn_reinforcements", "Calls for backup", "Chance a zombie calls more zombies when hit.", G_OTHER);
		a("camera_distance", "Camera distance", "How far the camera is in third person view.", G_OTHER);
		a("waypoint_transmit_range", "Shows on locator bar from", "How far away others see you on the locator bar.", G_OTHER);
		a("waypoint_receive_range", "Sees locator bar up to", "How far away you see others on the locator bar.", G_OTHER);
	}

	/** null = no friendly name known (a modded trait); the editor then shows the game's own name. */
	public static Info attribute(String path) { return ATTR.get(path); }

	public static int groupOrder(String g) {
		return switch (g) {
			case G_BASICS -> 0; case G_ABIL -> 1; case G_MOVE -> 2; case G_DEFENSE -> 3; case G_FIGHT -> 4;
			case G_MINE -> 5; case G_HORSE -> 6; case G_OTHER -> 7; case G_EFFECTS -> 8; default -> 9;
		};
	}
}

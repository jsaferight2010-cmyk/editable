package dev.editable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Everything edited for a world. Saved as editable.json inside the world folder. */
public final class WorldSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static volatile WorldSettings INSTANCE = new WorldSettings();
	private static transient Path file;

	public double explosionSize = 1.0;
	/** 0 = vanilla, 1 = always fire, 2 = never fire */
	public int explosionFire = 0;
	public double damageToPlayers = 1.0;
	public double damageToMobs = 1.0;
	public double damageByPlayers = 1.0;
	/** How fast items wear out: 1 = vanilla, 0 = never, 2 = twice as fast. */
	public double durabilityWear = 1.0;
	public double xpMultiplier = 1.0;
	public double hungerMultiplier = 1.0;
	public double mobDropMultiplier = 1.0;
	public double gameSpeed = 20.0;
	/** Size also scales walking speed, jumping, gravity, step height, reach and safe fall height. */
	public boolean sizeAffectsMovement = true;
	/** entity type id -> attribute id -> base value, applied to every mob of that type. */
	public Map<String, Map<String, Double>> typeAttributes = new LinkedHashMap<>();

	public static void load(MinecraftServer server) {
		file = server.getWorldPath(LevelResource.ROOT).resolve("editable.json");
		WorldSettings s = null;
		try {
			if (Files.exists(file)) try (Reader r = Files.newBufferedReader(file)) { s = GSON.fromJson(r, WorldSettings.class); }
		} catch (Exception e) {
			Editable.LOG.warn("Could not read editable.json: {}", e.toString());
		}
		if (s == null) s = new WorldSettings();
		if (s.typeAttributes == null) s.typeAttributes = new LinkedHashMap<>();
		INSTANCE = s;
		try { server.tickRateManager().setTickRate((float) Math.max(0.1, s.gameSpeed)); } catch (Throwable ignored) {}
	}

	public static void save() {
		if (file == null) return;
		try (Writer w = Files.newBufferedWriter(file)) { GSON.toJson(INSTANCE, w); }
		catch (Exception e) { Editable.LOG.warn("Could not save editable.json: {}", e.toString()); }
	}

	public static void reset() { INSTANCE = new WorldSettings(); file = null; }
}

package dev.editable.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * What the editor remembers between openings (and between game sessions): the last tab, the page and
 * search on each tab, and anything you typed but didn't save yet. Stored in config/editable-client.json.
 */
public final class ClientState {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ClientState instance;

	public String lastTab = "you";
	public Map<String, Integer> page = new HashMap<>();
	public Map<String, String> search = new HashMap<>();
	/** "tab|key" -> text typed but not saved yet */
	public Map<String, String> drafts = new HashMap<>();
	/** "key" -> last option picked, for choices the game can't report (like time of day) */
	public Map<String, Integer> choice = new HashMap<>();

	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("editable-client.json"); }

	public static ClientState get() {
		if (instance == null) {
			try (Reader r = Files.newBufferedReader(file())) { instance = GSON.fromJson(r, ClientState.class); }
			catch (Exception ignored) {}
			if (instance == null) instance = new ClientState();
			if (instance.page == null) instance.page = new HashMap<>();
			if (instance.search == null) instance.search = new HashMap<>();
			if (instance.drafts == null) instance.drafts = new HashMap<>();
			if (instance.choice == null) instance.choice = new HashMap<>();
		}
		return instance;
	}

	public static void save() {
		if (instance == null) return;
		try { Files.createDirectories(file().getParent()); try (Writer w = Files.newBufferedWriter(file())) { GSON.toJson(instance, w); } }
		catch (Exception ignored) {}
	}
}

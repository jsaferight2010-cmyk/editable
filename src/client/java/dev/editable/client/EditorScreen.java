package dev.editable.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.editable.net.EditPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The editor: tabs, a search box, and a page of editable values. Every change goes straight to the game. */
public final class EditorScreen extends Screen {
	private static final String[][] TABS = {{"target", "Target"}, {"you", "You"}, {"item", "Held item"}, {"world", "World"}, {"rules", "Gamerules"}};

	private final int entityId;
	private String tab;
	private String title = "Loading...";
	private final List<Entry> entries = new ArrayList<>();
	private String search = "";
	private int page = 0;
	private EditBox searchBox;
	/** For the automated test. */
	public static volatile int lastEntryCount;

	record Entry(String key, String label, String value, String type, String group) {}

	public EditorScreen(int entityId, String tab) {
		super(Component.literal("Editable"));
		this.entityId = entityId;
		this.tab = tab;
	}

	static void receive(String json) {
		if (!(Minecraft.getInstance().gui.screen() instanceof EditorScreen s)) return;
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		if (!o.get("tab").getAsString().equals(s.tab)) return; // an old answer for another tab
		s.title = o.get("title").getAsString();
		s.entries.clear();
		for (JsonElement el : o.getAsJsonArray("entries")) {
			JsonObject e = el.getAsJsonObject();
			String label = e.get("l").getAsString();
			if (e.has("lk")) {
				String lk = e.get("lk").getAsString();
				if (Language.getInstance().has(lk)) label = Language.getInstance().getOrDefault(lk) + "  (" + label + ")";
			}
			s.entries.add(new Entry(e.get("k").getAsString(), label, e.get("v").getAsString(), e.get("t").getAsString(), e.get("g").getAsString()));
		}
		lastEntryCount = s.entries.size();
		s.rebuildWidgets();
	}

	private void switchTab(String t) {
		tab = t;
		page = 0;
		title = "Loading...";
		entries.clear();
		rebuildWidgets();
		ClientPlayNetworking.send(new EditPayloads.Request(entityId, t));
	}

	private void send(String key, String value) {
		ClientPlayNetworking.send(new EditPayloads.Apply(entityId, tab, key, value));
	}

	private List<Entry> visible() {
		if (search.isBlank()) return entries;
		String q = search.toLowerCase(Locale.ROOT);
		List<Entry> out = new ArrayList<>();
		for (Entry e : entries) if ((e.label + " " + e.key + " " + e.group).toLowerCase(Locale.ROOT).contains(q)) out.add(e);
		return out;
	}

	@Override
	protected void init() {
		int w = Math.min(460, this.width - 20), left = (this.width - w) / 2;
		int y = 6;

		// tabs
		int tw = (w - 4 * 4) / TABS.length;
		for (int t = 0; t < TABS.length; t++) {
			String id = TABS[t][0];
			Button b = Button.builder(Component.literal(TABS[t][1]), x -> switchTab(id)).pos(left + t * (tw + 4), y).size(tw, 20).build();
			b.active = !id.equals(tab);
			addRenderableWidget(b);
		}
		y += 24;
		addRenderableWidget(new StringWidget(left, y, w, 12, Component.literal(title), this.font));
		y += 14;

		searchBox = new EditBox(this.font, left, y, w, 18, Component.literal("Search"));
		searchBox.setHint(Component.literal("Search everything (e.g. scale, speed, sharpness, fire)..."));
		searchBox.setValue(search);
		searchBox.setResponder(s -> { if (!s.equals(search)) { search = s; page = 0; rebuildWidgets(); } });
		addRenderableWidget(searchBox);
		y += 22;

		List<Entry> list = visible();
		int rowH = 22;
		int perPage = Math.max(1, (this.height - y - 30) / rowH);
		int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
		page = Math.max(0, Math.min(page, pages - 1));
		int valueW = 110, setW = 44, labelW = w - valueW - setW - 8;

		String lastGroup = null;
		for (int n = page * perPage; n < Math.min(list.size(), (page + 1) * perPage); n++) {
			Entry e = list.get(n);
			String label = e.group.equals(lastGroup) ? e.label : "[" + e.group + "] " + e.label;
			lastGroup = e.group;
			StringWidget lw = new StringWidget(left, y + 5, labelW, 12, Component.literal(label), this.font);
			lw.setTooltip(Tooltip.create(Component.literal(e.group + "\n" + e.label + "\n" + e.key)));
			addRenderableWidget(lw);
			if (e.type.equals("bool")) {
				boolean on = Boolean.parseBoolean(e.value);
				addRenderableWidget(Button.builder(Component.literal(on ? "ON" : "OFF"), b -> send(e.key, String.valueOf(!on)))
						.pos(left + labelW + 4, y).size(valueW + setW + 4, 20).build());
			} else {
				EditBox box = new EditBox(this.font, left + labelW + 4, y + 1, valueW, 18, Component.literal(e.label));
				box.setMaxLength(4096);
				box.setValue(e.value);
				addRenderableWidget(box);
				addRenderableWidget(Button.builder(Component.literal("Set"), b -> send(e.key, box.getValue()))
						.pos(left + labelW + 8 + valueW, y).size(setW, 20)
						.tooltip(Tooltip.create(Component.literal(e.type.equals("text") ? "Any text" : "Any number, no limits"))).build());
			}
			y += rowH;
		}
		if (list.isEmpty()) addRenderableWidget(new StringWidget(left, y + 4, w, 12, Component.literal(entries.isEmpty() ? "Loading..." : "Nothing matches your search"), this.font));

		int by = this.height - 24;
		Button prev = Button.builder(Component.literal("< Prev"), b -> { page--; rebuildWidgets(); }).pos(left, by).size(70, 20).build();
		prev.active = page > 0;
		addRenderableWidget(prev);
		addRenderableWidget(new StringWidget(left + 74, by + 5, w - 74 * 2 - 74, 12,
				Component.literal("Page " + (page + 1) + "/" + pages + "  ·  " + list.size() + " things"), this.font));
		Button next = Button.builder(Component.literal("Next >"), b -> { page++; rebuildWidgets(); }).pos(left + w - 144, by).size(70, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).pos(left + w - 70, by).size(70, 20).build());

		if (!search.isEmpty()) setInitialFocus(searchBox);
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void onClose() { this.minecraft.gui.setScreen(null); }
}

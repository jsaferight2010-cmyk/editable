package dev.editable.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.editable.net.EditPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
import java.util.Objects;

/**
 * The editor. Tabs across the top, a search box, then one row per thing you can change:
 * its name and a short explanation on the left; on the right a box to type in (or an ON/OFF or choice
 * button), a check mark to save it and a curved arrow that puts just that one thing back to normal.
 * It remembers your tab, page, search and anything you typed but didn't save.
 */
public final class EditorScreen extends Screen {
	static final String[][] TABS = {{"target", "This mob"}, {"you", "Me"}, {"item", "My item"}, {"world", "World"}, {"rules", "Game rules"}};
	private static final int ROW = 26;
	private static final int PANEL = 0xE0101622, BAR = 0xFF1E2A44, STRIPE = 0x18FFFFFF, EDGE = 0xFF3B5A8C;

	private final int entityId;
	private String tab;
	private String title = "Loading...";
	private final List<Entry> entries = new ArrayList<>();
	private int left, w, listTop, listBottom;
	/** For the automated test. */
	public static volatile int lastEntryCount;

	record Entry(String key, String label, String value, String type, String group, String def, String hint, List<String[]> options) {
		boolean header() { return type.equals("header"); }
	}

	public EditorScreen(int entityId, String tab) {
		super(Component.literal("Editable"));
		this.entityId = entityId;
		this.tab = tab;
		ClientState.get().lastTab = tab;
	}

	private ClientState st() { return ClientState.get(); }
	private String search() { return st().search.getOrDefault(tab, ""); }
	private int page() { return st().page.getOrDefault(tab, 0); }
	private void setPage(int p) { st().page.put(tab, p); }

	static void receive(String json) {
		if (!(Minecraft.getInstance().gui.screen() instanceof EditorScreen s)) return;
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		if (!o.get("tab").getAsString().equals(s.tab)) return; // an old answer for another tab
		s.title = o.get("title").getAsString();
		s.entries.clear();
		Language lang = Language.getInstance();
		for (JsonElement el : o.getAsJsonArray("entries")) {
			JsonObject e = el.getAsJsonObject();
			String label = e.get("l").getAsString();
			if (e.has("lk") && lang.has(e.get("lk").getAsString())) label = lang.getOrDefault(e.get("lk").getAsString());
			List<String[]> opts = null;
			if (e.has("o")) {
				opts = new ArrayList<>();
				for (JsonElement p : e.getAsJsonArray("o")) { JsonArray a = p.getAsJsonArray(); opts.add(new String[]{a.get(0).getAsString(), a.get(1).getAsString()}); }
			}
			Entry entry = new Entry(e.get("k").getAsString(), label, e.get("v").getAsString(), e.get("t").getAsString(), e.get("g").getAsString(),
					e.has("d") ? e.get("d").getAsString() : null, e.has("h") ? e.get("h").getAsString() : null, opts);
			s.entries.add(entry);
			// a draft that now matches the real value was saved: forget it
			String dk = s.tab + "|" + entry.key;
			if (entry.value.equals(s.st().drafts.get(dk))) s.st().drafts.remove(dk);
		}
		lastEntryCount = s.entries.size();
		s.rebuildWidgets();
	}

	private void switchTab(String t) {
		tab = t;
		st().lastTab = t;
		title = "Loading...";
		entries.clear();
		rebuildWidgets();
		ClientPlayNetworking.send(new EditPayloads.Request(entityId, t));
	}

	private void send(String key, String value) {
		ClientPlayNetworking.send(new EditPayloads.Apply(entityId, tab, key, value));
	}

	/** Search results with a gold header row before each group. */
	private List<Entry> rows() {
		String q = search().toLowerCase(Locale.ROOT).trim();
		List<Entry> out = new ArrayList<>();
		String group = null;
		for (Entry e : entries) {
			if (!q.isEmpty() && !(e.label + " " + e.key + " " + e.group + " " + Objects.toString(e.hint, "")).toLowerCase(Locale.ROOT).contains(q)) continue;
			if (!e.group.equals(group)) { group = e.group; out.add(new Entry("", e.group, "", "header", e.group, null, null, null)); }
			out.add(e);
		}
		return out;
	}

	private static net.minecraft.network.chat.MutableComponent c(String s, ChatFormatting... f) { return Component.literal(s).withStyle(f); }

	private String fit(String s, int width) {
		if (this.font.width(s) <= width) return s;
		while (s.length() > 1 && this.font.width(s + "...") > width) s = s.substring(0, s.length() - 1);
		return s + "...";
	}

	@Override
	protected void init() {
		w = Math.min(520, this.width - 16);
		left = (this.width - w) / 2;
		int y = 6;

		addRenderableWidget(new StringWidget(left, y + 2, w, 10, c("EDITABLE  -  change anything", ChatFormatting.GOLD, ChatFormatting.BOLD), this.font));
		y += 16;
		int tw = (w - 4 * (TABS.length - 1)) / TABS.length;
		for (int t = 0; t < TABS.length; t++) {
			String id = TABS[t][0];
			boolean on = id.equals(tab);
			Button b = Button.builder(on ? c(TABS[t][1], ChatFormatting.YELLOW, ChatFormatting.BOLD) : Component.literal(TABS[t][1]), x -> switchTab(id))
					.pos(left + t * (tw + 4), y).size(tw, 20).build();
			b.active = !on;
			addRenderableWidget(b);
		}
		y += 24;
		addRenderableWidget(new StringWidget(left + 2, y, w - 4, 10, c(fit(title, w - 4), ChatFormatting.WHITE), this.font));
		y += 13;

		EditBox searchBox = new EditBox(this.font, left, y, w, 18, Component.literal("Search"));
		searchBox.setHint(c("Type to find something (like size, speed, sharpness, fire)...", ChatFormatting.DARK_GRAY));
		searchBox.setMaxLength(100);
		searchBox.setValue(search());
		searchBox.setResponder(s -> { if (!s.equals(search())) { st().search.put(tab, s); setPage(0); rebuildWidgets(); } });
		addRenderableWidget(searchBox);
		y += 22;

		listTop = y;
		listBottom = this.height - 28;
		List<Entry> list = rows();
		int perPage = Math.max(1, (listBottom - listTop) / ROW);
		int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
		setPage(Math.max(0, Math.min(page(), pages - 1)));

		int ctrlW = 148, labelW = w - ctrlW - 10, cx = left + w - ctrlW;
		for (int n = page() * perPage; n < Math.min(list.size(), (page() + 1) * perPage); n++) {
			Entry e = list.get(n);
			if (e.header()) {
				addRenderableWidget(new StringWidget(left + 4, y + 10, w - 8, 10, c(e.label.toUpperCase(Locale.ROOT), ChatFormatting.GOLD, ChatFormatting.BOLD), this.font));
				y += ROW;
				continue;
			}
			row(e, y, labelW, cx);
			y += ROW;
		}
		if (list.isEmpty()) addRenderableWidget(new StringWidget(left + 4, y + 6, w - 8, 10,
				c(entries.isEmpty() ? (title.equals("Loading...") ? "Loading..." : "Nothing to change here.") : "Nothing matches \"" + search() + "\". Try another word.", ChatFormatting.GRAY), this.font));

		int by = this.height - 24;
		Button prev = Button.builder(Component.literal("< Back"), b -> { setPage(page() - 1); rebuildWidgets(); }).pos(left, by).size(70, 20).build();
		prev.active = page() > 0;
		addRenderableWidget(prev);
		addRenderableWidget(new StringWidget(left + 74, by + 6, w - 74 - 150, 10,
				c("Page " + (page() + 1) + " of " + pages, ChatFormatting.GRAY), this.font));
		Button next = Button.builder(Component.literal("Next >"), b -> { setPage(page() + 1); rebuildWidgets(); }).pos(left + w - 146, by).size(70, 20).build();
		next.active = page() < pages - 1;
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(c("Done", ChatFormatting.GREEN), b -> onClose()).pos(left + w - 72, by).size(72, 20).build());
	}

	private void row(Entry e, int y, int labelW, int cx) {
		String dk = tab + "|" + e.key;
		String draft = st().drafts.get(dk);
		boolean changed = e.def != null && !same(e.value, e.def);
		String normal = e.def != null ? "  (normal: " + optionLabel(e, e.def) + ")" : "";
		String shownLabel = fit(e.label, labelW - this.font.width(normal));
		Component title = c(shownLabel, changed ? ChatFormatting.AQUA : ChatFormatting.WHITE).append(c(normal, ChatFormatting.DARK_GRAY));
		StringWidget name = new StringWidget(left + 6, y + 3, labelW, 10, title, this.font);
		String sub = draft != null ? "Not saved yet - press the green check to save" : Objects.toString(e.hint, "");
		StringWidget hint = new StringWidget(left + 6, y + 14, labelW, 10, c(fit(sub, labelW), draft != null ? ChatFormatting.YELLOW : ChatFormatting.GRAY), this.font);
		Tooltip tip = Tooltip.create(Component.literal(e.label + (e.hint != null ? "\n" + e.hint : "") + (e.def != null ? "\nNormal: " + optionLabel(e, e.def) : "")));
		name.setTooltip(tip);
		hint.setTooltip(tip);
		addRenderableWidget(name);
		addRenderableWidget(hint);

		int resetX = cx + 108;
		switch (e.type) {
			case "bool" -> {
				boolean on = Boolean.parseBoolean(e.value);
				addRenderableWidget(Button.builder(on ? c("ON", ChatFormatting.GREEN, ChatFormatting.BOLD) : c("OFF", ChatFormatting.RED), b -> send(e.key, String.valueOf(!on)))
						.pos(cx, y + 2).size(104, 20).tooltip(Tooltip.create(Component.literal(on ? "Click to turn it off" : "Click to turn it on"))).build());
			}
			case "choice" -> {
				List<String[]> o = e.options;
				int idx = indexOf(o, e.value);
				if (idx < 0) idx = st().choice.getOrDefault(e.key, -1);
				final int cur = idx;
				String shown = cur >= 0 ? o.get(cur)[1] : "Choose...";
				addRenderableWidget(Button.builder(c(shown + "  >", ChatFormatting.WHITE), b -> {
					int nx = (cur + 1) % o.size();
					st().choice.put(e.key, nx);
					send(e.key, o.get(nx)[0]);
					if (indexOf(o, e.value) < 0) rebuildWidgets(); // value the game can't report: show the pick now
				}).pos(cx, y + 2).size(104, 20).tooltip(Tooltip.create(Component.literal("Click to switch to the next choice"))).build());
			}
			default -> {
				EditBox box = new EditBox(this.font, cx, y + 3, 80, 18, Component.literal(e.label));
				box.setMaxLength(4096);
				box.setValue(draft != null ? draft : e.value);
				box.moveCursorToStart(false);
				if (draft != null) box.setTextColor(0xFFFFFF55);
				box.setResponder(s -> {
					if (s.equals(e.value)) st().drafts.remove(dk); else st().drafts.put(dk, s);
					box.setTextColor(s.equals(e.value) ? 0xFFE0E0E0 : 0xFFFFFF55);
				});
				box.setTooltip(Tooltip.create(Component.literal(e.type.equals("text") ? "Type any text" : "Type any number. No limits: tiny, huge or negative.")));
				addRenderableWidget(box);
				addRenderableWidget(Button.builder(c("✔", ChatFormatting.GREEN), b -> send(e.key, box.getValue()))
						.pos(cx + 82, y + 2).size(22, 20).tooltip(Tooltip.create(Component.literal("Save this"))).build());
			}
		}
		if (e.def != null) {
			Button reset = Button.builder(c("Reset", ChatFormatting.AQUA), b -> { st().drafts.remove(dk); send(e.key, e.def); })
					.pos(resetX, y + 2).size(40, 20).tooltip(Tooltip.create(Component.literal("Back to normal (" + optionLabel(e, e.def) + ")"))).build();
			reset.active = changed || draft != null;
			addRenderableWidget(reset);
		}
	}

	private static int indexOf(List<String[]> o, String v) {
		if (o == null) return -1;
		for (int i = 0; i < o.size(); i++) if (o.get(i)[0].equals(v)) return i;
		return -1;
	}

	private static String optionLabel(Entry e, String v) {
		int i = indexOf(e.options, v);
		if (i >= 0) return e.options.get(i)[1];
		if (e.type.equals("bool")) return Boolean.parseBoolean(v) ? "ON" : "OFF";
		if (e.type.equals("text")) return v.isEmpty() ? "empty" : v;
		return v;
	}

	private static boolean same(String a, String b) {
		if (a.equals(b)) return true;
		try { return Double.parseDouble(a) == Double.parseDouble(b); } catch (Exception x) { return false; }
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.extractBackground(g, mouseX, mouseY, partial);
		g.fill(left - 6, 2, left + w + 6, this.height - 2, PANEL);
		g.outline(left - 6, 2, w + 12, this.height - 4, EDGE);
		g.fill(left - 5, 3, left + w + 5, 20, BAR);
		List<Entry> list = rows();
		int perPage = Math.max(1, (listBottom - listTop) / ROW);
		int y = listTop;
		for (int n = page() * perPage, i = 0; n < Math.min(list.size(), (page() + 1) * perPage); n++, i++, y += ROW) {
			if (list.get(n).header()) g.fill(left, y + 20, left + w, y + 21, 0x80FFAA00);
			else if (i % 2 == 0) g.fill(left, y, left + w, y + ROW - 1, STRIPE);
		}
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void removed() { ClientState.save(); super.removed(); }

	@Override
	public void onClose() { this.minecraft.gui.setScreen(null); }
}

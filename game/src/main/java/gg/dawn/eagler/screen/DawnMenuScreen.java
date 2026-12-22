package gg.dawn.eagler.screen;

import gg.dawn.eagler.DawnClient;
import gg.dawn.eagler.HudModule;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Dawn's mod menu, laid out like its shipped settings window (assets/dawn/ui/modmenu/settings-window.xml,
 * settings.css, mods-tab.xml, mods.css, mod-card.xml, controls.css): a 1304 x 724 window with the logo and date
 * above, a tab row, category chips + search, and a 4-column grid of 305 x 210 mod cards. Opening a card's settings
 * shows its controls in two columns. Sizes are Dawn's design px scaled to the screen.
 */
public class DawnMenuScreen extends Screen {
	private enum Tab {
		MODS,
		SETTINGS
	}

	private final Screen parent;
	private Tab tab = Tab.MODS;
	private Module.Category category;
	private Module selected;
	private double scroll;
	private Setting.Num dragging;
	private int dragX;
	private int dragW;
	private Setting.Key listening;
	private boolean listeningMenuKey;
	private EditBox search;
	private String query = "";

	// Layout (GUI px), recomputed every frame.
	private float u;
	private int winX, winY, winW;
	private int titleY, controlsY, contentY, contentH;
	private int listX, listY, listW, listH;

	public DawnMenuScreen(Screen parent) {
		super(Component.literal("Dawn Mods"));
		this.parent = parent;
	}

	public DawnMenuScreen(Screen parent, Module open) {
		this(parent);
		this.selected = open;
	}

	private void layout() {
		float base = DawnUi.unit(this.width, this.height);
		this.u = Math.min(base, Math.min((this.width - 16) / 1304.0F, (this.height - 16) / 908.0F));
		this.u = Math.max(0.2F, this.u);
		this.winW = DawnUi.px(1304, this.u);
		this.winX = (this.width - this.winW) / 2;
		int total = DawnUi.px(64 + 40 + 64 + 16 + 724, this.u);
		this.winY = Math.max(4, (this.height - total) / 2);
		this.titleY = this.winY;
		this.controlsY = this.titleY + DawnUi.px(64 + 40, this.u);
		this.contentY = this.controlsY + DawnUi.px(64 + 16, this.u);
		this.contentH = DawnUi.px(724, this.u);
		int pad = DawnUi.px(24, this.u);
		this.listX = this.winX + pad;
		this.listW = this.winW - pad * 2;
		this.listY = this.contentY + DawnUi.px(76, this.u);
		this.listH = this.contentY + this.contentH - this.listY - pad;
	}

	@Override
	protected void init() {
		this.layout();
		int boxW = DawnUi.px(310, this.u);
		int boxH = DawnUi.px(40, this.u);
		int bx = this.winX + this.winW - DawnUi.px(24, this.u) - boxW;
		int by = this.contentY + DawnUi.px(24, this.u);
		this.search = new EditBox(this.font, bx + DawnUi.px(16, this.u), by + (boxH - 8) / 2, boxW - DawnUi.px(56, this.u), 10, Component.literal("Search"));
		this.search.setBordered(false);
		this.search.setMaxLength(50);
		this.search.setTextColor(DawnUi.TEXT);
		this.search.setHint(Component.literal("Search"));
		this.search.setValue(this.query);
		this.search.setResponder(s -> {
			this.query = s;
			this.scroll = 0;
		});
		this.search.visible = this.selected == null && this.tab == Tab.MODS;
		this.addRenderableWidget(this.search);
	}

	private List<Module> visibleModules() {
		List<Module> out = new ArrayList<>();
		String q = this.query.toLowerCase(Locale.ROOT).trim();
		for (Module m : DawnClient.modules()) {
			if (this.category != null && m.category != this.category) {
				continue;
			}
			if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q) && !m.description.toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			out.add(m);
		}
		return out;
	}

	private int cardW() {
		return (this.listW - DawnUi.px(12, this.u) * 3) / 4;
	}

	private int cardH() {
		return DawnUi.px(210, this.u);
	}

	private boolean detailOpen() {
		return this.selected != null || this.tab == Tab.SETTINGS;
	}

	private int contentHeight() {
		if (this.detailOpen()) {
			int rows = (this.settingRows().size() + 1) / 2;
			return rows * (this.rowH() + DawnUi.px(8, this.u)) + DawnUi.px(70, this.u);
		}
		int rows = (this.visibleModules().size() + 3) / 4;
		return rows * (this.cardH() + DawnUi.px(12, this.u));
	}

	private int viewHeight() {
		if (this.detailOpen()) {
			int pad = DawnUi.px(24, this.u);
			return this.contentH - pad * 3 - DawnUi.px(64, this.u);
		}
		return this.listH;
	}

	private void clampScroll() {
		this.scroll = Math.max(0, Math.min(Math.max(0, this.contentHeight() - this.viewHeight()), this.scroll));
	}

	// ------------------------------------------------------------------ render

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (this.minecraft.level == null) {
			super.extractBackground(g, mouseX, mouseY, a);
		}
		// --overlay-mod-menu: #000 0% -> rgba(0,0,0,.7) 14% -> transparent 100%
		int split = Math.round(this.height * 0.14F);
		g.fillGradient(0, 0, this.width, split, 0xFF000000, 0xB3000000);
		g.fillGradient(0, split, this.width, this.height, 0xB3000000, 0x00000000);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		try {
			this.extractDawn(g, mouseX, mouseY, a);
		} catch (RuntimeException e) {
			// Fail closed: leave the Dawn screen rather than crash the game.
			this.minecraft.execute(() -> this.minecraft.gui.setScreen(this.parent));
		}
	}

	private void extractDawn(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.layout();
		this.clampScroll();
		this.search.visible = !this.detailOpen();
		this.renderTitleRow(g);
		this.renderControlsRow(g, mouseX, mouseY);
		DawnUi.gradientBlock(g, this.winX, this.contentY, this.winW, this.contentH, this.u, false, false);
		if (this.detailOpen()) {
			this.renderDetail(g, mouseX, mouseY);
		} else {
			this.renderFilterRow(g, mouseX, mouseY);
			this.renderGrid(g, mouseX, mouseY);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
		this.renderTabTooltip(g, mouseX, mouseY);
	}

	private void renderTitleRow(GuiGraphicsExtractor g) {
		int logoH = DawnUi.px(64, this.u);
		int logoW = DawnUi.px(45, this.u);
		DawnUi.image(g, "window_logo", this.winX, this.titleY, logoW, logoH, 58, 64);
		int bx = this.winX + logoW + DawnUi.px(56, this.u);
		int bh = DawnUi.px(40, this.u);
		int by = this.titleY + (logoH - bh) / 2;
		String[] dt = DawnMenus.dateTime();
		float s = DawnUi.textScale(14, this.u);
		Component date = DawnUi.label(dt[0], true);
		Component time = Component.literal(dt[1]);
		int gap = DawnUi.px(12, this.u);
		int total = DawnUi.width(this.font, date, s) + gap + DawnUi.width(this.font, time, s);
		// the block grows to fit the date and time (it used to cut into the time on small windows)
		int bw = Math.max(DawnUi.px(260, this.u), total + 2 * DawnUi.px(20, this.u));
		DawnUi.gradientBlock(g, bx, by, bw, bh, this.u, false, false);
		float tx = bx + (bw - total) / 2.0F;
		float ty = by + (bh - 8 * s) / 2.0F;
		DawnUi.text(g, this.font, date, tx, ty, s, DawnUi.TEXT, false);
		DawnUi.text(g, this.font, time, tx + DawnUi.width(this.font, date, s) + gap, ty, s, DawnUi.SECONDARY_NEUTRAL, false);
		// the unofficial note fills what's left on the right: a shorter line, then smaller, never over the time
		int room = this.winX + this.winW - (bx + bw + DawnUi.px(24, this.u));
		if (room <= 0) {
			return;
		}
		float bs = DawnUi.textScale(12, this.u);
		Component note = Component.literal("Unofficial Eaglercraft port - not endorsed by DigitalIngot");
		if (DawnUi.width(this.font, note, bs) > room) {
			note = Component.literal("Unofficial - not endorsed by DigitalIngot");
		}
		int nw = DawnUi.width(this.font, note, bs);
		if (nw > room) {
			bs = bs * room / (float) nw;
			nw = DawnUi.width(this.font, note, bs);
		}
		float ny = by + (bh - 8 * bs) / 2.0F;
		DawnUi.text(g, this.font, note, this.winX + this.winW - nw, ny, bs, DawnUi.SECONDARY_NEUTRAL, false);
	}

	private int tabW() {
		return DawnUi.px(72, this.u);
	}

	private static final String[] TAB_ICONS = {"dawn_mods", "edit_mods", "gear"};
	private static final String[] TAB_TIPS = {"Mods", "Edit HUD", "Settings"};

	private void renderControlsRow(GuiGraphicsExtractor g, int mx, int my) {
		int h = DawnUi.px(64, this.u);
		int x = this.winX;
		for (int i = 0; i < 3; i++) {
			boolean active = i == 0 && this.tab == Tab.MODS || i == 2 && this.tab == Tab.SETTINGS;
			boolean hover = Ui.inside(mx, my, x, this.controlsY, this.tabW(), h);
			DawnUi.gradientBlock(g, x, this.controlsY, this.tabW(), h, this.u, hover, active);
			int is = DawnUi.px(24, this.u);
			DawnUi.icon(g, TAB_ICONS[i], x + (this.tabW() - is) / 2, this.controlsY + (h - is) / 2, is, DawnUi.TEXT);
			x += this.tabW() + DawnUi.px(12, this.u);
		}
		int cs = DawnUi.px(48, this.u);
		int cx = this.winX + this.winW - cs;
		int cy = this.controlsY + (h - cs) / 2;
		boolean hover = Ui.inside(mx, my, cx, cy, cs, cs);
		DawnUi.button(g, cx, cy, cs, cs, this.u, DawnUi.CONTRAST, 0x4DF97316, hover);
		int is = DawnUi.px(20, this.u);
		DawnUi.icon(g, "close", cx + (cs - is) / 2, cy + (cs - is) / 2, is, DawnUi.TEXT);
	}

	private void renderTabTooltip(GuiGraphicsExtractor g, int mx, int my) {
		int h = DawnUi.px(64, this.u);
		int x = this.winX;
		for (int i = 0; i < 3; i++) {
			if (Ui.inside(mx, my, x, this.controlsY, this.tabW(), h)) {
				float s = DawnUi.textScale(14, this.u);
				Component t = DawnUi.label(TAB_TIPS[i].toUpperCase(), true);
				int tw = DawnUi.width(this.font, t, s);
				int pad = DawnUi.px(10, this.u);
				int top = this.controlsY + h + DawnUi.px(6, this.u);
				int left = x + this.tabW() / 2 - tw / 2 - pad;
				g.nextStratum();
				DawnUi.round(g, left, top, tw + pad * 2, Math.round(8 * s) + pad, DawnUi.px(8, this.u), 0xE0151820);
				DawnUi.text(g, this.font, t, left + pad, top + pad / 2.0F, s, DawnUi.TEXT, false);
			}
			x += this.tabW() + DawnUi.px(12, this.u);
		}
	}

	private String[] chipLabels() {
		String[] out = new String[Module.Category.values().length + 1];
		out[0] = "All";
		for (Module.Category c : Module.Category.values()) {
			out[c.ordinal() + 1] = c.label;
		}
		return out;
	}

	private int[] chipWidths() {
		String[] labels = this.chipLabels();
		int[] w = new int[labels.length];
		float s = DawnUi.textScale(14, this.u);
		for (int i = 0; i < labels.length; i++) {
			w[i] = Math.max(DawnUi.px(80, this.u), DawnUi.width(this.font, DawnUi.label(labels[i].toUpperCase(), true), s) + DawnUi.px(30, this.u));
		}
		return w;
	}

	private void renderFilterRow(GuiGraphicsExtractor g, int mx, int my) {
		int y = this.contentY + DawnUi.px(24, this.u);
		int h = DawnUi.px(40, this.u);
		int x = this.winX + DawnUi.px(24, this.u);
		String[] labels = this.chipLabels();
		int[] widths = this.chipWidths();
		float s = DawnUi.textScale(14, this.u);
		for (int i = 0; i < labels.length; i++) {
			boolean chosen = i == 0 ? this.category == null : this.category != null && this.category.ordinal() == i - 1;
			boolean hover = Ui.inside(mx, my, x, y, widths[i], h);
			if (chosen) {
				DawnUi.button(g, x, y, widths[i], h, this.u, DawnUi.CONTRAST, 0x4DF97316, hover);
			} else {
				DawnUi.button(g, x, y, widths[i], h, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			}
			Component t = DawnUi.label(labels[i].toUpperCase(), true);
			DawnUi.textCentered(g, this.font, t, x + widths[i] / 2.0F, y + (h - 8 * s) / 2.0F, s, chosen || hover ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
			x += widths[i] + DawnUi.px(12, this.u);
		}
		int boxW = DawnUi.px(310, this.u);
		int bx = this.winX + this.winW - DawnUi.px(24, this.u) - boxW;
		DawnUi.round(g, bx, y, boxW, h, DawnUi.px(8, this.u), 0x14EDEDED);
		int is = DawnUi.px(16, this.u);
		DawnUi.icon(g, "search", bx + boxW - DawnUi.px(28, this.u), y + (h - is) / 2, is, DawnUi.SECONDARY_NEUTRAL);
	}

	private void renderGrid(GuiGraphicsExtractor g, int mx, int my) {
		List<Module> mods = this.visibleModules();
		int cw = this.cardW();
		int ch = this.cardH();
		int gap = DawnUi.px(12, this.u);
		g.enableScissor(this.listX - 4, this.listY, this.listX + this.listW + 4, this.listY + this.listH);
		if (mods.isEmpty()) {
			float s = DawnUi.textScale(16, this.u);
			DawnUi.textCentered(g, this.font, Component.literal("No mods match your search"), this.listX + this.listW / 2.0F, this.listY + DawnUi.px(40, this.u), s,
				DawnUi.SECONDARY_NEUTRAL, false);
		}
		boolean inList = Ui.inside(mx, my, this.listX, this.listY, this.listW, this.listH);
		for (int i = 0; i < mods.size(); i++) {
			Module m = mods.get(i);
			int x = this.listX + i % 4 * (cw + gap);
			int y = this.listY + i / 4 * (ch + gap) - (int)this.scroll;
			if (y + ch < this.listY || y > this.listY + this.listH) {
				continue;
			}
			this.renderCard(g, m, x, y, cw, ch, inList ? mx : -1, inList ? my : -1);
		}
		g.disableScissor();
		this.renderScrollbar(g, this.listY, this.listH);
	}

	private void renderCard(GuiGraphicsExtractor g, Module m, int x, int y, int w, int h, int mx, int my) {
		boolean enabled = m.isEnabled();
		boolean hover = Ui.inside(mx, my, x, y, w, h);
		DawnUi.gradientBlock(g, x, y, w, h, this.u, hover, false);
		int pad = DawnUi.px(24, this.u);
		float ns = DawnUi.textScale(20, this.u);
		Component name = Component.literal(Ui.trim(this.font, m.name, Math.round((w - pad * 2) / ns)));
		DawnUi.text(g, this.font, name, x + pad, y + pad, ns, enabled ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
		// Icon area (top 67, 56 tall): a lettered tile in place of Dawn's online icon.
		int iconH = DawnUi.px(56, this.u);
		int iconY = y + DawnUi.px(67, this.u);
		DawnUi.round(g, x + (w - iconH) / 2, iconY, iconH, iconH, DawnUi.px(8, this.u), enabled ? 0x1FEDEDED : 0x0DEDEDED);
		float is = DawnUi.textScale(26, this.u);
		Component letters = DawnUi.label(initials(m.name), true);
		DawnUi.textCentered(g, this.font, letters, x + w / 2.0F, iconY + (iconH - 8 * is) / 2.0F, is, enabled ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
		int bh = DawnUi.px(40, this.u);
		int by = y + h - pad - bh;
		if (!m.settings.isEmpty()) {
			boolean gearHover = Ui.inside(mx, my, x + pad, by, bh, bh);
			DawnUi.button(g, x + pad, by, bh, bh, this.u, gearHover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			int gs = DawnUi.px(20, this.u);
			DawnUi.icon(g, "gear", x + pad + (bh - gs) / 2, by + (bh - gs) / 2, gs, gearHover ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL);
		}
		int tw = this.toggleW(w);
		int tx = x + w - pad - tw;
		boolean toggleHover = Ui.inside(mx, my, tx, by, tw, bh);
		if (enabled) {
			DawnUi.button(g, tx, by, tw, bh, this.u, DawnUi.SUCCESS, 0x4D8CCF2D, toggleHover);
		} else {
			DawnUi.button(g, tx, by, tw, bh, this.u, toggleHover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
		}
		float bs = DawnUi.textScale(16, this.u);
		Component state = DawnUi.label(enabled ? "ENABLED" : "DISABLED", true);
		DawnUi.textCentered(g, this.font, state, tx + tw / 2.0F, by + (bh - 8 * bs) / 2.0F, bs, enabled ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
	}

	private int toggleW(int cardW) {
		int pad = DawnUi.px(24, this.u);
		int bh = DawnUi.px(40, this.u);
		return Math.min(DawnUi.px(205, this.u), cardW - pad * 2 - bh - DawnUi.px(8, this.u));
	}

	private static String initials(String name) {
		StringBuilder b = new StringBuilder();
		for (String part : name.split(" ")) {
			if (!part.isEmpty() && Character.isLetterOrDigit(part.charAt(0))) {
				b.append(Character.toUpperCase(part.charAt(0)));
			}
			if (b.length() == 2) {
				break;
			}
		}
		return b.length() == 0 ? "?" : b.toString();
	}

	private void renderScrollbar(GuiGraphicsExtractor g, int top, int viewH) {
		int total = this.contentHeight();
		if (total <= viewH) {
			return;
		}
		int x = this.winX + this.winW - DawnUi.px(12, this.u);
		int barH = Math.max(12, viewH * viewH / total);
		int barY = top + (int)((viewH - barH) * (this.scroll / (total - viewH)));
		DawnUi.round(g, x, barY, Math.max(2, DawnUi.px(4, this.u)), barH, 1, 0x40EDEDED);
	}

	// ------------------------------------------------------------------ detail (module settings)

	private List<Setting<?>> settingRows() {
		List<Setting<?>> rows = new ArrayList<>();
		if (this.selected == null) {
			rows.add(DawnClient.menuKey);
			Module general = this.general();
			if (general != null) {
				rows.addAll(general.settings);
			}
			return rows;
		}
		rows.addAll(this.selected.settings);
		return rows;
	}

	private Module general() {
		for (Module m : DawnClient.modules()) {
			if (m.id.equals("general")) {
				return m;
			}
		}
		return null;
	}

	private int rowH() {
		return Math.max(12, DawnUi.px(40, this.u));
	}

	private void renderDetail(GuiGraphicsExtractor g, int mx, int my) {
		int pad = DawnUi.px(24, this.u);
		int headerH = DawnUi.px(64, this.u);
		int hx = this.winX + pad;
		int hy = this.contentY + pad;
		int hw = this.winW - pad * 2;
		DawnUi.gradientBlock(g, hx, hy, hw, headerH, this.u, false, false);
		int back = DawnUi.px(40, this.u);
		int backX = hx + DawnUi.px(12, this.u);
		int backY = hy + (headerH - back) / 2;
		boolean backHover = Ui.inside(mx, my, backX, backY, back, back);
		DawnUi.gradientBlock(g, backX, backY, back, back, this.u, backHover, false);
		int as = DawnUi.px(16, this.u);
		DawnUi.icon(g, "arrow_left", backX + (back - as) / 2, backY + (back - as) / 2, as, DawnUi.TEXT);
		String title = this.selected != null ? this.selected.name : "Dawn Settings";
		String subtitle = this.selected != null ? this.selected.description : "Menu key and general options";
		float ts = DawnUi.textScale(20, this.u);
		float ss = DawnUi.textScale(14, this.u);
		int textX = backX + back + DawnUi.px(16, this.u);
		DawnUi.text(g, this.font, DawnUi.label(title.toUpperCase(), true), textX, hy + headerH / 2.0F - 8 * ts - 1, ts, DawnUi.TEXT, false);
		DawnUi.text(g, this.font, Component.literal(subtitle), textX, hy + headerH / 2.0F + 2, ss, DawnUi.SECONDARY_NEUTRAL, false);
		if (this.selected != null) {
			int tw = DawnUi.px(205, this.u);
			int tb = DawnUi.px(40, this.u);
			int tx = hx + hw - DawnUi.px(12, this.u) - tw;
			int ty = hy + (headerH - tb) / 2;
			boolean enabled = this.selected.isEnabled();
			boolean hover = Ui.inside(mx, my, tx, ty, tw, tb);
			if (enabled) {
				DawnUi.button(g, tx, ty, tw, tb, this.u, DawnUi.SUCCESS, 0x4D8CCF2D, hover);
			} else {
				DawnUi.button(g, tx, ty, tw, tb, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			}
			float bs = DawnUi.textScale(16, this.u);
			DawnUi.textCentered(g, this.font, DawnUi.label(enabled ? "ENABLED" : "DISABLED", true), tx + tw / 2.0F, ty + (tb - 8 * bs) / 2.0F, bs,
				enabled ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
		}

		int top = hy + headerH + pad;
		int bottom = this.contentY + this.contentH - pad;
		g.enableScissor(this.winX, top, this.winX + this.winW, bottom);
		List<Setting<?>> rows = this.settingRows();
		int colGap = DawnUi.px(64, this.u);
		int colW = (hw - colGap) / 2;
		int rowH = this.rowH();
		int rowGap = DawnUi.px(8, this.u);
		for (int i = 0; i < rows.size(); i++) {
			int x = hx + i % 2 * (colW + colGap);
			int y = top + i / 2 * (rowH + rowGap) - (int)this.scroll;
			if (y + rowH < top || y > bottom) {
				continue;
			}
			this.renderRow(g, rows.get(i), x, y, colW, rowH, mx, my);
		}
		if (this.selected != null) {
			int resetY = top + (rows.size() + 1) / 2 * (rowH + rowGap) + DawnUi.px(12, this.u) - (int)this.scroll;
			int rw = DawnUi.px(180, this.u);
			int rh = DawnUi.px(40, this.u);
			boolean hover = Ui.inside(mx, my, hx, resetY, rw, rh);
			DawnUi.button(g, hx, resetY, rw, rh, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			float bs = DawnUi.textScale(14, this.u);
			DawnUi.textCentered(g, this.font, DawnUi.label("RESET MOD", true), hx + rw / 2.0F, resetY + (rh - 8 * bs) / 2.0F, bs,
				hover ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
		}
		g.disableScissor();
		this.renderScrollbar(g, top, bottom - top);
	}

	private void renderRow(GuiGraphicsExtractor g, Setting<?> s, int x, int y, int w, int h, int mx, int my) {
		float ns = DawnUi.textScale(16, this.u);
		int controlW = this.controlW(s);
		Component name = DawnUi.label(Ui.trim(this.font, s.name, Math.round((w - controlW - DawnUi.px(26, this.u)) / ns)), true);
		DawnUi.text(g, this.font, name, x, y + (h - 8 * ns) / 2.0F, ns, DawnUi.SECONDARY_NEUTRAL, false);
		int cx = x + w - controlW;
		boolean hover = Ui.inside(mx, my, cx, y, controlW, h);
		float vs = DawnUi.textScale(14, this.u);
		if (s instanceof Setting.Bool b) {
			int tw = DawnUi.px(48, this.u);
			int th = DawnUi.px(24, this.u);
			int ty = y + (h - th) / 2;
			int bg = b.on() ? (hover ? 0x408CCF2D : 0x268CCF2D) : (hover ? 0x40EDEDED : 0x26EDEDED);
			DawnUi.round(g, cx + controlW - tw, ty, tw, th, th / 2, bg);
			int knob = DawnUi.px(16, this.u);
			int kx = b.on() ? cx + controlW - DawnUi.px(20, this.u) : cx + controlW - tw + DawnUi.px(4, this.u);
			DawnUi.round(g, kx, ty + (th - knob) / 2, knob, knob, knob / 2, b.on() ? DawnUi.SUCCESS : DawnUi.SECONDARY_NEUTRAL);
		} else if (s instanceof Setting.Num n) {
			Component value = Component.literal(n.display());
			int valueW = DawnUi.px(56, this.u);
			int sw = controlW - valueW - DawnUi.px(8, this.u);
			int ty = y + h / 2;
			g.fill(cx, ty - 1, cx + sw, ty + 1, 0x337A7A7A);
			int fx = cx + (int)Math.round(n.fraction() * sw);
			g.fill(cx, ty - 1, fx, ty + 1, DawnUi.CONTRAST);
			int thumb = DawnUi.px(12, this.u);
			DawnUi.round(g, fx - thumb / 2, ty - thumb / 2, thumb, thumb, thumb / 2, DawnUi.TEXT);
			DawnUi.text(g, this.font, value, cx + controlW - DawnUi.width(this.font, value, vs), y + (h - 8 * vs) / 2.0F, vs, DawnUi.TEXT, false);
		} else if (s instanceof Setting.Mode mode) {
			int bh = DawnUi.px(32, this.u);
			int by = y + (h - bh) / 2;
			DawnUi.button(g, cx, by, controlW, bh, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			float ty = by + (bh - 8 * vs) / 2.0F;
			DawnUi.text(g, this.font, Component.literal("<"), cx + DawnUi.px(10, this.u), ty, vs, DawnUi.SECONDARY_NEUTRAL, false);
			DawnUi.text(g, this.font, Component.literal(">"), cx + controlW - DawnUi.px(10, this.u) - 6 * vs, ty, vs, DawnUi.SECONDARY_NEUTRAL, false);
			Component label = Component.literal(Ui.trim(this.font, mode.mode(), Math.round((controlW - DawnUi.px(40, this.u)) / vs)));
			DawnUi.textCentered(g, this.font, label, cx + controlW / 2.0F, ty, vs, DawnUi.TEXT, false);
		} else if (s instanceof Setting.Color c) {
			int sw = DawnUi.px(32, this.u);
			int sh = DawnUi.px(24, this.u);
			int sy = y + (h - sh) / 2;
			DawnUi.round(g, cx + controlW - sw, sy, sw, sh, DawnUi.px(4, this.u), 0xFF000000 | c.argb() & 0xFFFFFF);
			Component hex = Component.literal(c.display());
			DawnUi.text(g, this.font, hex, cx + controlW - sw - DawnUi.px(8, this.u) - DawnUi.width(this.font, hex, vs), y + (h - 8 * vs) / 2.0F, vs,
				DawnUi.SECONDARY_NEUTRAL, false);
		} else if (s instanceof Setting.Key k) {
			boolean waiting = k == DawnClient.menuKey ? this.listeningMenuKey : this.listening == k;
			int bh = DawnUi.px(32, this.u);
			int by = y + (h - bh) / 2;
			if (waiting) {
				DawnUi.button(g, cx, by, controlW, bh, this.u, DawnUi.CONTRAST, 0, false);
			} else {
				DawnUi.button(g, cx, by, controlW, bh, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0, false);
			}
			Component t = DawnUi.label(waiting ? "PRESS A KEY" : k.display(), true);
			DawnUi.textCentered(g, this.font, t, cx + controlW / 2.0F, by + (bh - 8 * vs) / 2.0F, vs, DawnUi.TEXT, false);
		}
	}

	private int controlW(Setting<?> s) {
		if (s instanceof Setting.Bool) {
			return DawnUi.px(48, this.u);
		}
		if (s instanceof Setting.Num) {
			return DawnUi.px(260, this.u);
		}
		if (s instanceof Setting.Color) {
			return DawnUi.px(140, this.u);
		}
		return DawnUi.px(200, this.u);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		this.layout();
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		this.listening = null;
		this.listeningMenuKey = false;
		if (this.search.visible && super.mouseClicked(event, doubleClick)) {
			return true;
		}
		this.search.setFocused(false);

		int h = DawnUi.px(64, this.u);
		int cs = DawnUi.px(48, this.u);
		if (Ui.inside(mx, my, this.winX + this.winW - cs, this.controlsY + (h - cs) / 2, cs, cs)) {
			this.onClose();
			return true;
		}
		int x = this.winX;
		for (int i = 0; i < 3; i++) {
			if (Ui.inside(mx, my, x, this.controlsY, this.tabW(), h)) {
				if (i == 0) {
					this.tab = Tab.MODS;
					this.selected = null;
				} else if (i == 1) {
					DawnClient.save();
					this.minecraft.gui.setScreen(new HudEditorScreen(this));
				} else {
					this.tab = Tab.SETTINGS;
					this.selected = null;
				}
				this.scroll = 0;
				return true;
			}
			x += this.tabW() + DawnUi.px(12, this.u);
		}

		if (this.detailOpen()) {
			return this.clickDetail(mx, my, button);
		}

		int y = this.contentY + DawnUi.px(24, this.u);
		int ch = DawnUi.px(40, this.u);
		int cx = this.winX + DawnUi.px(24, this.u);
		int[] widths = this.chipWidths();
		for (int i = 0; i < widths.length; i++) {
			if (Ui.inside(mx, my, cx, y, widths[i], ch)) {
				this.category = i == 0 ? null : Module.Category.values()[i - 1];
				this.scroll = 0;
				return true;
			}
			cx += widths[i] + DawnUi.px(12, this.u);
		}
		int boxW = DawnUi.px(310, this.u);
		if (Ui.inside(mx, my, this.winX + this.winW - DawnUi.px(24, this.u) - boxW, y, boxW, ch)) {
			this.setFocused(this.search);
			this.search.setFocused(true);
			return true;
		}

		if (!Ui.inside(mx, my, this.listX, this.listY, this.listW, this.listH)) {
			return false;
		}
		List<Module> mods = this.visibleModules();
		int cw = this.cardW();
		int cardH = this.cardH();
		int gap = DawnUi.px(12, this.u);
		int pad = DawnUi.px(24, this.u);
		int bh = DawnUi.px(40, this.u);
		for (int i = 0; i < mods.size(); i++) {
			Module m = mods.get(i);
			int x0 = this.listX + i % 4 * (cw + gap);
			int y0 = this.listY + i / 4 * (cardH + gap) - (int)this.scroll;
			if (!Ui.inside(mx, my, x0, y0, cw, cardH)) {
				continue;
			}
			int by = y0 + cardH - pad - bh;
			int tw = this.toggleW(cw);
			boolean toggle = Ui.inside(mx, my, x0 + cw - pad - tw, by, tw, bh);
			if (toggle || m.settings.isEmpty()) {
				m.toggle();
			} else {
				this.selected = m;
				this.scroll = 0;
			}
			return true;
		}
		return false;
	}

	private boolean clickDetail(double mx, double my, int button) {
		int pad = DawnUi.px(24, this.u);
		int headerH = DawnUi.px(64, this.u);
		int hx = this.winX + pad;
		int hy = this.contentY + pad;
		int hw = this.winW - pad * 2;
		int back = DawnUi.px(40, this.u);
		if (Ui.inside(mx, my, hx + DawnUi.px(12, this.u), hy + (headerH - back) / 2, back, back)) {
			this.selected = null;
			this.tab = Tab.MODS;
			this.scroll = 0;
			return true;
		}
		if (this.selected != null) {
			int tw = DawnUi.px(205, this.u);
			int tb = DawnUi.px(40, this.u);
			if (Ui.inside(mx, my, hx + hw - DawnUi.px(12, this.u) - tw, hy + (headerH - tb) / 2, tw, tb)) {
				this.selected.toggle();
				return true;
			}
		}
		int top = hy + headerH + pad;
		List<Setting<?>> rows = this.settingRows();
		int colGap = DawnUi.px(64, this.u);
		int colW = (hw - colGap) / 2;
		int rowH = this.rowH();
		int rowGap = DawnUi.px(8, this.u);
		for (int i = 0; i < rows.size(); i++) {
			int x = hx + i % 2 * (colW + colGap);
			int y = top + i / 2 * (rowH + rowGap) - (int)this.scroll;
			Setting<?> s = rows.get(i);
			int controlW = this.controlW(s);
			if (Ui.inside(mx, my, x, y, colW, rowH)) {
				this.clickControl(s, x + colW - controlW, controlW, mx, button);
				DawnClient.markDirty();
				return true;
			}
		}
		int resetY = top + (rows.size() + 1) / 2 * (rowH + rowGap) + DawnUi.px(12, this.u) - (int)this.scroll;
		if (this.selected != null && Ui.inside(mx, my, hx, resetY, DawnUi.px(180, this.u), DawnUi.px(40, this.u))) {
			Module m = this.selected;
			boolean was = m.isEnabled();
			m.resetAll();
			if (m.isEnabled() != was) {
				m.setEnabled(!m.isEnabled());
				m.setEnabled(!m.isEnabled());
			}
			DawnClient.markDirty();
			return true;
		}
		return false;
	}

	private void clickControl(Setting<?> s, int cx, int controlW, double mx, int button) {
		if (s instanceof Setting.Bool b) {
			b.toggle();
		} else if (s instanceof Setting.Num n) {
			int valueW = DawnUi.px(56, this.u);
			int sw = controlW - valueW - DawnUi.px(8, this.u);
			if (sw > 0 && mx >= cx - 4 && mx <= cx + sw + 4) {
				this.dragging = n;
				this.dragX = cx;
				this.dragW = sw;
				n.setFraction((mx - cx) / sw);
			}
		} else if (s instanceof Setting.Mode mode) {
			mode.cycle(button == 1 || mx < cx + controlW / 2.0 ? -1 : 1);
		} else if (s instanceof Setting.Color c) {
			if (button == 1) {
				c.cycleAlpha();
			} else {
				c.cycle(1);
			}
		} else if (s instanceof Setting.Key k) {
			if (button == 1) {
				k.set(-1);
			} else if (k == DawnClient.menuKey) {
				this.listeningMenuKey = true;
			} else {
				this.listening = k;
			}
		}
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		if (this.dragging != null && this.dragW > 0) {
			this.dragging.setFraction((event.x() - this.dragX) / this.dragW);
			DawnClient.markDirty();
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		this.dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		this.layout();
		this.scroll -= scrollY * DawnUi.px(60, this.u);
		this.clampScroll();
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.listeningMenuKey) {
			if (!event.isEscape()) {
				DawnClient.menuKey.set(event.key());
				DawnClient.markDirty();
			}
			this.listeningMenuKey = false;
			return true;
		}
		if (this.listening != null) {
			this.listening.set(event.isEscape() ? -1 : event.key());
			this.listening = null;
			DawnClient.markDirty();
			return true;
		}
		if (this.search.visible && this.search.isFocused() && !event.isEscape()) {
			return super.keyPressed(event);
		}
		if (DawnClient.menuKey.matches(event.key())) {
			this.onClose();
			return true;
		}
		if (event.isEscape() && this.detailOpen()) {
			this.selected = null;
			this.tab = Tab.MODS;
			this.scroll = 0;
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		DawnClient.save();
		this.minecraft.gui.setScreen(this.parent);
	}

	/** Used by the HUD editor to jump straight to a module's settings. */
	public void openModule(HudModule module) {
		this.selected = module;
		this.category = null;
		this.tab = Tab.MODS;
		this.scroll = 0;
	}
}

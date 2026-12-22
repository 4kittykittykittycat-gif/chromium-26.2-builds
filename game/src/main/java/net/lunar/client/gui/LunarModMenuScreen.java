package net.lunar.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.lunar.client.Lunar;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Lunar's mod menu: header with the Lunar wordmark, search, category tabs and a grid of
 * mod cards. Each card shows the feature icon and name over an ENABLED / DISABLED strip;
 * the cog opens that mod's options.
 */
public final class LunarModMenuScreen extends Screen {
	private static final int CARD_W = 92;
	private static final int CARD_H = 84;
	private static final int GAP = 8;
	private static final int STRIP_H = 16;
	private static final int HEADER_H = 60;
	private static final int FOOTER_H = 36;
	private static final int ICON = 28;
	private static final int SEARCH_W = 124;
	private static final int SEARCH_H = 18;
	private static final Identifier COG = Identifier.fromNamespaceAndPath("lunar", "icons/mainmenu/cog-20x20.png");

	private final @Nullable Screen parent;
	private @Nullable ModuleCategory filter;
	private String query = "";
	private int scroll;
	private float shownScroll;
	private int rows;
	private EditBox search;
	private final LunarScrollbar bar = new LunarScrollbar();
	private long hudNoticeUntil;

	private int px;
	private int py;
	private int pw;
	private int ph;
	private int cols;
	private int headerH = HEADER_H;
	private int[] tabX = new int[0];
	private int[] tabY = new int[0];

	public LunarModMenuScreen(@Nullable Screen parent) {
		super(Component.literal("Lunar Client"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(this.width - 40, 5 * CARD_W + 4 * GAP + 32);
		cols = Math.max(1, (pw - 32 + GAP) / (CARD_W + GAP));
		pw = cols * CARD_W + (cols - 1) * GAP + 32;
		// category tabs, on more than one line when the panel is narrow
		ModuleCategory[] cats = ModuleCategory.values();
		tabX = new int[cats.length + 1];
		tabY = new int[cats.length + 1];
		int tx = 0;
		int ty = 0;
		for (int i = 0; i < tabX.length; i++) {
			int w = tabWidth(i);
			if (tx > 0 && tx + w > pw - 32) {
				tx = 0;
				ty += 18;
			}
			tabX[i] = tx;
			tabY[i] = ty;
			tx += w + 4;
		}
		headerH = HEADER_H + ty;
		// size the panel so the grid shows whole rows only (nothing half cut off)
		int room = this.height - 24 - headerH - FOOTER_H;
		rows = Math.max(1, Math.min(3, (room + GAP) / (CARD_H + GAP)));
		ph = headerH + rows * (CARD_H + GAP) - GAP + FOOTER_H;
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		int sx = px + pw - 16 - SEARCH_W;
		int sy = py + 13;
		search = new EditBox(this.font, sx + 7, sy + 5, SEARCH_W - 14, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setTextColor(0xFFFFFFFF);
		search.setValue(query);
		search.setResponder(s -> {
			query = s;
			scroll = 0;
		});
		this.addRenderableWidget(search);
	}

	/** Tab 0 is ALL, then the categories in order. */
	private static String tabLabel(int i) {
		return i == 0 ? "ALL" : ModuleCategory.values()[i - 1].displayName().toUpperCase(Locale.ROOT);
	}

	private int tabWidth(int i) {
		return LunarTheme.width(this.font, tabLabel(i)) + 16;
	}

	private List<Module> visible() {
		List<Module> out = new ArrayList<>();
		String q = query.trim().toLowerCase(Locale.ROOT);
		for (Module m : Lunar.modules().all()) {
			if (filter != null && m.category() != filter) {
				continue;
			}
			if (!q.isEmpty() && !m.name().toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			out.add(m);
		}
		return out;
	}

	private int gridTop() {
		return py + headerH;
	}

	private int gridBottom() {
		return gridTop() + rows * (CARD_H + GAP) - GAP;
	}

	private int maxScroll(int count) {
		int totalRows = (count + cols - 1) / cols;
		return Math.max(0, totalRows - rows) * (CARD_H + GAP);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, this.width, this.height, LunarTheme.BACKDROP);
		Lunar.renderTitleBackground(g, this.width, this.height); // falling snow (Christmas theme)
		LunarTheme.roundRect(g, px - 1, py - 1, pw + 2, ph + 2, 9, LunarTheme.PANEL_BORDER);
		LunarTheme.roundRect(g, px, py, pw, ph, 8, LunarTheme.PANEL);

		// header: wordmark, search field, category tabs
		int logoW = Math.min(130, pw - 32 - SEARCH_W - 6); // smaller beside the search field in a narrow panel
		int logoH = logoW * 20 / 130;
		LunarIcons.draw(g, LunarIcons.LOGO, px + 16, py + 12 + (20 - logoH) / 2, logoW, logoH);
		int sx = px + pw - 16 - SEARCH_W;
		int sy = py + 13;
		if (search.isFocused()) {
			LunarTheme.roundRect(g, sx - 1, sy - 1, SEARCH_W + 2, SEARCH_H + 2, 6, LunarTheme.ACCENT);
		}
		LunarTheme.roundRect(g, sx, sy, SEARCH_W, SEARCH_H, 5, LunarTheme.CARD);
		if (search.getValue().isEmpty() && !search.isFocused()) {
			LunarTheme.text(g, this.font, "Search mods...", sx + 7, LunarTheme.textY(sy, SEARCH_H), LunarTheme.TEXT_DIM);
		}
		for (int i = 0; i < tabX.length; i++) {
			tab(g, px + 16 + tabX[i], py + 40 + tabY[i], tabLabel(i), i == 0 ? filter == null : filter == ModuleCategory.values()[i - 1], mouseX, mouseY);
		}

		List<Module> mods = visible();
		int max = maxScroll(mods.size());
		scroll = Math.max(0, Math.min(scroll, max));
		shownScroll += (scroll - shownScroll) * 0.35f;
		if (Math.abs(scroll - shownScroll) < 0.5f) {
			shownScroll = scroll;
		}
		int off = Math.round(shownScroll);
		g.enableScissor(px, gridTop(), px + pw, gridBottom());
		for (int i = 0; i < mods.size(); i++) {
			int col = i % cols;
			int row = i / cols;
			int x = px + 16 + col * (CARD_W + GAP);
			int y = gridTop() + row * (CARD_H + GAP) - off;
			if (y + CARD_H < gridTop() || y > gridBottom()) {
				continue;
			}
			card(g, mods.get(i), x, y, mouseX, mouseY);
		}
		g.disableScissor();
		if (mods.isEmpty()) {
			LunarTheme.centered(g, this.font, "No mods found", px + pw / 2, gridTop() + 40, LunarTheme.TEXT_DIM);
		}

		// slim scrollbar in the right margin (draggable)
		bar.layout(px + pw - 9, gridTop(), gridBottom(), max);
		bar.render(g, shownScroll, mouseX, mouseY);

		// footer: Edit HUD Layout + Done
		footerButton(g, px + 16, py + ph - 28, 120, "EDIT HUD LAYOUT", mouseX, mouseY);
		if (System.currentTimeMillis() < hudNoticeUntil) {
			LunarTheme.text(g, this.font, "Join a world to edit your HUD layout", px + 16 + 120 + 10,
					LunarTheme.textY(py + ph - 28, 20), LunarTheme.TEXT_DIM);
		}
		footerButton(g, px + pw - 16 - 70, py + ph - 28, 70, "DONE", mouseX, mouseY);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private int tab(GuiGraphicsExtractor g, int x, int y, String label, boolean active, int mx, int my) {
		int w = LunarTheme.width(this.font, label) + 16;
		boolean hover = LunarTheme.inside(mx, my, x, y, w, 14);
		LunarTheme.roundRect(g, x, y, w, 14, 7, active ? LunarTheme.ACCENT : (hover ? LunarTheme.CARD_HOVER : LunarTheme.CARD));
		LunarTheme.text(g, this.font, label, x + 8, LunarTheme.textY(y, 14), active || hover ? LunarTheme.TEXT : LunarTheme.TEXT_DIM);
		return x + w + 4;
	}

	private void card(GuiGraphicsExtractor g, Module m, int x, int y, int mx, int my) {
		boolean hover = LunarTheme.inside(mx, my, x, y, CARD_W, CARD_H - STRIP_H);
		LunarTheme.roundTop(g, x, y, CARD_W, CARD_H - STRIP_H, 6, hover ? LunarTheme.CARD_HOVER : LunarTheme.CARD);

		int ix = x + (CARD_W - ICON) / 2;
		int iy = y + 11;
		Identifier icon = LunarIcons.forModule(m);
		if (icon != null) {
			LunarIcons.draw(g, icon, ix, iy, ICON, ICON);
		} else {
			LunarTheme.roundRect(g, ix, iy, ICON, ICON, 7, 0xFF2E2E38);
			LunarTheme.bold(g, this.font, m.name().substring(0, 1).toUpperCase(Locale.ROOT),
					ix + (ICON - LunarTheme.width(this.font, m.name().substring(0, 1).toUpperCase(Locale.ROOT))) / 2,
					LunarTheme.textY(iy, ICON), LunarTheme.TEXT);
		}
		String name = m.name();
		if (LunarTheme.width(this.font, name) > CARD_W - 10) {
			while (name.length() > 3 && LunarTheme.width(this.font, name + "...") > CARD_W - 10) {
				name = name.substring(0, name.length() - 1);
			}
			name = name.trim() + "...";
		}
		LunarTheme.centered(g, this.font, name, x + CARD_W / 2, y + 47, LunarTheme.TEXT);

		// cog (options), only for mods that have settings
		if (!m.settings().isEmpty()) {
			boolean cogHover = LunarTheme.inside(mx, my, x + CARD_W - 18, y + 3, 15, 15);
			if (cogHover) {
				LunarTheme.roundRect(g, x + CARD_W - 18, y + 3, 15, 15, 4, 0x26FFFFFF);
			}
			LunarIcons.draw(g, COG, x + CARD_W - 15, y + 6, 9, 9);
		}

		boolean stripHover = LunarTheme.inside(mx, my, x, y + CARD_H - STRIP_H, CARD_W, STRIP_H);
		int color = m.isEnabled()
				? (stripHover ? LunarTheme.ENABLED_HOVER : LunarTheme.ENABLED)
				: (stripHover ? LunarTheme.DISABLED_HOVER : LunarTheme.DISABLED);
		LunarTheme.roundBottom(g, x, y + CARD_H - STRIP_H, CARD_W, STRIP_H, 6, color);
		LunarTheme.centered(g, this.font, m.isEnabled() ? "ENABLED" : "DISABLED", x + CARD_W / 2,
				LunarTheme.textY(y + CARD_H - STRIP_H, STRIP_H), LunarTheme.TEXT);
	}

	private void footerButton(GuiGraphicsExtractor g, int x, int y, int w, String label, int mx, int my) {
		boolean hover = LunarTheme.inside(mx, my, x, y, w, 20);
		LunarTheme.roundRect(g, x, y, w, 20, 5, hover ? LunarTheme.CARD_HOVER : LunarTheme.CARD);
		LunarTheme.centered(g, this.font, label, x + w / 2, LunarTheme.textY(y, 20), LunarTheme.TEXT);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		double mx = event.x();
		double my = event.y();

		// tabs
		for (int i = 0; i < tabX.length; i++) {
			if (LunarTheme.inside(mx, my, px + 16 + tabX[i], py + 40 + tabY[i], tabWidth(i), 14)) {
				filter = i == 0 ? null : ModuleCategory.values()[i - 1];
				scroll = 0;
				return true;
			}
		}

		// footer
		if (LunarTheme.inside(mx, my, px + 16, py + ph - 28, 120, 20)) {
			if (this.minecraft.level == null || this.minecraft.player == null) {
				hudNoticeUntil = System.currentTimeMillis() + 3000;
			} else {
				this.minecraft.gui.setScreen(new LunarHudEditorScreen(this));
			}
			return true;
		}

		// scrollbar (drag with the mouse)
		int barScroll = bar.press(mx, my, shownScroll);
		if (barScroll >= 0) {
			scroll = barScroll;
			shownScroll = barScroll;
			return true;
		}
		if (LunarTheme.inside(mx, my, px + pw - 16 - 70, py + ph - 28, 70, 20)) {
			this.onClose();
			return true;
		}

		// cards
		if (my < gridTop() || my >= gridBottom()) {
			return false;
		}
		List<Module> mods = visible();
		for (int i = 0; i < mods.size(); i++) {
			int x = px + 16 + (i % cols) * (CARD_W + GAP);
			int y = gridTop() + (i / cols) * (CARD_H + GAP) - Math.round(shownScroll);
			if (!LunarTheme.inside(mx, my, x, y, CARD_W, CARD_H)) {
				continue;
			}
			Module m = mods.get(i);
			boolean cog = LunarTheme.inside(mx, my, x + CARD_W - 18, y + 3, 15, 15);
			if (cog || event.button() == 1) {
				if (!m.settings().isEmpty()) {
					this.minecraft.gui.setScreen(new LunarModOptionsScreen(this, m));
				}
			} else {
				m.toggle();
				Lunar.config().markDirty();
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (bar.isDragging()) {
			scroll = bar.drag(event.y());
			shownScroll = scroll;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (bar.isDragging()) {
			bar.release();
			int step = CARD_H + GAP;
			scroll = Math.round(scroll / (float) step) * step; // settle on a whole row
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (scrollY != 0) {
			scroll -= (int) Math.signum(scrollY) * (CARD_H + GAP); // whole rows, animated
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Lunar.config().saveNow();
		this.minecraft.gui.setScreen(parent);
	}
}

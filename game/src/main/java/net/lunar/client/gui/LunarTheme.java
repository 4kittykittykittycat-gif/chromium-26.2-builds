package net.lunar.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** Lunar's menu palette and shape helpers, so every screen draws the same way. */
public final class LunarTheme {
	public static final int BACKDROP = 0x99000000;
	public static final int PANEL = 0xE6141418;
	public static final int PANEL_BORDER = 0x26FFFFFF;
	public static final int CARD = 0xFF1E1E24;
	public static final int CARD_HOVER = 0xFF2A2A32;
	public static final int FIELD = 0xFF101014;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_DIM = 0xFF9A9AA6;
	public static final int ENABLED = 0xFF2EB24A;
	public static final int ENABLED_HOVER = 0xFF37C756;
	public static final int DISABLED = 0xFFD13B3B;
	public static final int DISABLED_HOVER = 0xFFE24848;
	public static final int ACCENT = 0xFF3E8BFF;
	public static final int SWITCH_OFF = 0xFF44444E;

	private static final FontDescription ROBOTO = new FontDescription.Resource(Identifier.fromNamespaceAndPath("lunar", "roboto"));
	private static final FontDescription ROBOTO_BOLD = new FontDescription.Resource(Identifier.fromNamespaceAndPath("lunar", "roboto_bold"));

	private LunarTheme() {
	}

	/** Text in Lunar's menu font (Roboto, converted to a bitmap font by tools/make_bitmap_font.py). */
	public static Component lt(String s) {
		return Component.literal(s).withStyle(st -> st.withFont(ROBOTO));
	}

	public static Component ltBold(String s) {
		return Component.literal(s).withStyle(st -> st.withFont(ROBOTO_BOLD));
	}

	public static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) {
		g.text(f, lt(s).getVisualOrderText(), x, y, color, false);
	}

	public static void bold(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) {
		g.text(f, ltBold(s).getVisualOrderText(), x, y, color, false);
	}

	public static void centered(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) {
		Component c = lt(s);
		g.text(f, c.getVisualOrderText(), x - f.width(c) / 2, y, color, false);
	}

	/** y for text so its capitals sit centred in a box of height h starting at top. */
	public static int textY(int top, int h) {
		return top + (h - 7) / 2;
	}

	public static int width(Font f, String s) {
		return f.width(lt(s));
	}

	/**
	 * Filled rectangle with corners rounded by r GUI pixels. The corners are drawn at
	 * real screen-pixel resolution with anti-aliased edges, so they stay smooth at
	 * every GUI scale instead of showing GUI-pixel stair steps.
	 */
	public static void roundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		rounded(g, x, y, w, h, r, r, color);
	}

	/** Rounded rectangle with only the bottom corners rounded (card footer strips). */
	public static void roundBottom(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		rounded(g, x, y, w, h, 0, r, color);
	}

	/** Rounded rectangle with only the top corners rounded. */
	public static void roundTop(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		rounded(g, x, y, w, h, r, 0, color);
	}

	private static int guiScale() {
		int s = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
		return Math.max(1, s);
	}

	private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int rTop, int rBottom, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int maxR = Math.min(w, h) / 2;
		rTop = Math.max(0, Math.min(rTop, maxR));
		rBottom = Math.max(0, Math.min(rBottom, maxR));
		if (rTop == 0 && rBottom == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		int s = guiScale();
		g.pose().pushMatrix();
		g.pose().scale(1.0f / s, 1.0f / s);
		int px = x * s;
		int py = y * s;
		int pw = w * s;
		int ph = h * s;
		int rt = rTop * s;
		int rb = rBottom * s;
		g.fill(px, py + rt, px + pw, py + ph - rb, color);
		for (int i = 0; i < rt; i++) {
			edgeRow(g, px, pw, py + i, rt, rt - i - 0.5, color);
		}
		for (int i = 0; i < rb; i++) {
			edgeRow(g, px, pw, py + ph - rb + i, rb, i + 0.5, color);
		}
		g.pose().popMatrix();
	}

	/** One screen-pixel row of a rounded corner band, with a partially covered edge pixel. */
	private static void edgeRow(GuiGraphicsExtractor g, int px, int pw, int row, int r, double dy, int color) {
		double inset = r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy));
		int full = (int) Math.ceil(inset);
		if (px + full < px + pw - full) {
			g.fill(px + full, row, px + pw - full, row + 1, color);
		}
		double coverage = full - inset;
		if (full > 0 && coverage > 0.02) {
			int a = (int) Math.round(((color >>> 24) & 0xFF) * coverage);
			int c = (a << 24) | (color & 0xFFFFFF);
			g.fill(px + full - 1, row, px + full, row + 1, c);
			g.fill(px + pw - full, row, px + pw - full + 1, row + 1, c);
		}
	}

	/** Lunar-style on/off switch, 22x12. */
	public static void toggleSwitch(GuiGraphicsExtractor g, int x, int y, boolean on) {
		roundRect(g, x, y, 22, 12, 6, on ? ENABLED : SWITCH_OFF);
		int knob = on ? x + 11 : x + 1;
		roundRect(g, knob, y + 1, 10, 10, 5, 0xFFFFFFFF);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}

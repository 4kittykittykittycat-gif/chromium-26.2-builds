package gg.dawn.eagler.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small drawing helpers shared by the Dawn screens (Dawn-style dark theme). */
final class Ui {
	static final int PANEL = 0xF0111318;
	static final int SIDEBAR = 0xF00B0C10;
	static final int CARD = 0xFF1B1E26;
	static final int CARD_HOVER = 0xFF232733;
	static final int BORDER = 0xFF2B2F3B;
	static final int ACCENT = 0xFFF97316;
	static final int ACCENT_DIM = 0xFF8A3F0C;
	static final int TEXT = 0xFFFFFFFF;
	static final int MUTED = 0xFF9AA0AE;
	static final int OFF = 0xFF3A3F4C;

	private Ui() {
	}

	static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
		g.fill(x, y, x + w, y + h, border);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
	}

	static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 20, y + 10, on ? ACCENT : OFF);
		int knob = on ? x + 11 : x + 1;
		g.fill(knob, y + 1, knob + 8, y + 9, 0xFFFFFFFF);
	}

	static String trim(Font font, String s, int maxWidth) {
		if (font.width(s) <= maxWidth) {
			return s;
		}
		String dots = "...";
		int dw = font.width(dots);
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			if (font.width(b.toString() + s.charAt(i)) + dw > maxWidth) {
				break;
			}
			b.append(s.charAt(i));
		}
		return b + dots;
	}
}

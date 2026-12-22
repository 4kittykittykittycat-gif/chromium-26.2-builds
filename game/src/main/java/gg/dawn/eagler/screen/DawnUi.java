package gg.dawn.eagler.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Dawn's "Modern" theme, from assets/dawn/ui/theme/modern-tokens.css and modern.css. Layout values in the Dawn
 * screens are Dawn's design px (1920x1080); {@link #unit} converts them to GUI pixels for the current screen.
 */
public final class DawnUi {
	// Colour tokens (modern-tokens.css)
	public static final int PRIMARY_BG = 0xFF0D0F12;        // --primary-bg-color rgb(13,15,18)
	public static final int SECONDARY_BG = 0xFF0F1215;      // --secondary-bg-color rgb(15,18,21)
	public static final int CONTRAST = 0xFFF97316;          // --primary-contrast-color rgb(249,115,22)
	public static final int NEUTRAL = 0xFF2C3033;           // --primary-neutral-color rgb(44,48,51)
	public static final int TEXT = 0xFFEDEDED;              // --primary-text-color rgb(237,237,237)
	public static final int SECONDARY_NEUTRAL = 0xFF7A7A7A; // --secondary-neutral-color rgb(122,122,122)
	public static final int SUCCESS = 0xFF8CCF2D;          // --color-primary-success rgb(140,207,45)
	public static final int ERROR = 0xFFDD3538;            // --color-primary-error rgb(221,53,56)
	public static final int HOVER = 0xFF3F4956;            // --gradient-hover-color rgb(63,73,86)
	public static final int RING_LIGHT = 0xFF171B20;       // --gradient-ring-light rgb(23,27,32)
	public static final int RING_DARK = 0xFF0E1013;        // --gradient-ring-dark rgb(14,16,19)
	public static final int SECONDARY_BUTTON = 0x0DEDEDED; // --button-secondary-color rgba(237,237,237,.05)
	public static final int TEXT_05 = 0x0DEDEDED;
	public static final int TEXT_15 = 0x26EDEDED;

	private DawnUi() {
	}

	public static Identifier tex(String name) {
		return Identifier.withDefaultNamespace("textures/dawn/" + name + ".png");
	}

	/** Design px -> GUI px for a screen of this GUI size (Dawn lays out at 1920x1080). */
	public static float unit(int width, int height) {
		float u = Math.min(width / 1920.0F, height / 1080.0F);
		return Math.max(0.28F, Math.min(1.0F, u));
	}

	public static int px(float design, float u) {
		return Math.max(1, Math.round(design * u));
	}

	public static int withAlpha(int argb, float alpha) {
		int a = Math.round((argb >>> 24) * Math.max(0F, Math.min(1F, alpha)));
		return a << 24 | argb & 0xFFFFFF;
	}

	/** Filled rectangle with rounded corners of radius r (GUI px). */
	public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	/**
	 * Dawn's gradient block (client-gradient-block): a 3px ring around a -28deg fill, with a 140deg hover fill and an
	 * "active" layer.
	 */
	public static void gradientBlock(GuiGraphicsExtractor g, int x, int y, int w, int h, float u, boolean hover, boolean active) {
		int r = px(8, u);
		int ring = Math.max(1, px(3, u));
		round(g, x, y, w, h, r, active ? CONTRAST : RING_LIGHT);
		int ix = x + ring;
		int iy = y + ring;
		int iw = w - ring * 2;
		int ih = h - ring * 2;
		int ir = Math.max(0, r - ring);
		if (active) {
			round(g, ix, iy, iw, ih, ir, SECONDARY_BG);
			g.fillGradient(ix + ir, iy, ix + iw - ir, iy + ih, SECONDARY_BG, withAlpha(HOVER, 0.55F));
		} else if (hover) {
			round(g, ix, iy, iw, ih, ir, SECONDARY_BG);
			g.fillGradient(ix, iy + ir, ix + iw, iy + ih - ir, HOVER, SECONDARY_BG);
			g.fill(ix + ir, iy, ix + iw - ir, iy + ir, HOVER);
		} else {
			round(g, ix, iy, iw, ih, ir, PRIMARY_BG);
			g.fillGradient(ix, iy + ir, ix + iw, iy + ih - ir, PRIMARY_BG, SECONDARY_BG);
		}
	}

	/** featherButton: solid rounded button with an optional 3px hover ring. */
	public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, float u, int fill, int hoverRing, boolean hover) {
		int r = px(8, u);
		if (hover && hoverRing != 0) {
			int ring = Math.max(1, px(3, u));
			round(g, x - ring, y - ring, w + ring * 2, h + ring * 2, r + ring, hoverRing);
		}
		round(g, x, y, w, h, r, fill);
	}

	/** Scale factor for text of a given design font size (MC glyphs are 8px tall at scale 1). */
	public static float textScale(float designPx, float u) {
		float s = designPx * u / 8.0F;
		s = Math.round(s * 4.0F) / 4.0F;
		return Math.max(0.75F, Math.min(3.0F, s));
	}

	public static Component label(String text, boolean bold) {
		Component c = Component.literal(text);
		return bold ? Component.literal(text).withStyle(ChatFormatting.BOLD) : c;
	}

	public static int width(Font font, Component text, float scale) {
		return Math.round(font.width(text) * scale);
	}

	/** Draws text with its top-left at (x, y) at the given scale. */
	public static void text(GuiGraphicsExtractor g, Font font, Component text, float x, float y, float scale, int color, boolean shadow) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font, text, 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void textCentered(GuiGraphicsExtractor g, Font font, Component text, float cx, float y, float scale, int color, boolean shadow) {
		text(g, font, text, cx - font.width(text) * scale / 2.0F, y, scale, color, shadow);
	}

	/** Draws one of the white mask icons tinted with the given colour. */
	public static void icon(GuiGraphicsExtractor g, String name, int x, int y, int size, int color) {
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), x, y, 0.0F, 0.0F, size, size, 64, 64, 64, 64, color);
	}

	public static void image(GuiGraphicsExtractor g, String name, int x, int y, int w, int h, int texW, int texH) {
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), x, y, 0.0F, 0.0F, w, h, texW, texH, texW, texH);
	}

	/** Dawn's overlay gradients: black -> transparent from the top. */
	public static void topFade(GuiGraphicsExtractor g, int width, int height, float fraction, int topColor) {
		g.fillGradient(0, 0, width, Math.round(height * fraction), topColor, topColor & 0x00FFFFFF);
	}
}

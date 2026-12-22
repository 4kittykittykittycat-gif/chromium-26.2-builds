package eagler.oneclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** OneConfig-style controls, drawn with {@link Ui}. Sizes are in GUI pixels. */
public final class Controls {
   public static final float SWITCH_W = 20;
   public static final float SWITCH_H = 11;

   private Controls() {
   }

   public static void toggle(final GuiGraphicsExtractor g, final String key, final float x, final float y, final boolean on, final boolean hover) {
      Theme t = Theme.cur();
      float k = Anim.to(key + ":sw", on ? 1 : 0, 16);
      float h = Anim.hover(key + ":swh", hover);
      int off = t.light ? 0xFFB9BFCF : 0xFF3A454F;
      int bg = Theme.mix(off, Theme.accent(), k);
      Ui.round(g, x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, bg);
      if (h > 0) Ui.round(g, x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, Theme.withAlpha(0x22FFFFFF, h));
      float d = SWITCH_H - 3;
      float kx = x + 1.5F + (SWITCH_W - d - 3) * k;
      Ui.circle(g, kx + d / 2, y + SWITCH_H / 2, d / 2, 0xFFFFFFFF);
   }

   /** Track with a knob; returns nothing. Width w, knob on fraction f. */
   public static void slider(final GuiGraphicsExtractor g, final String key, final float x, final float cy, final float w, final double f, final int color, final boolean active) {
      Theme t = Theme.cur();
      float ff = Anim.to(key + ":sl", (float)f, active ? 60 : 22);
      Ui.round(g, x, cy - 1.5F, w, 3, 1.5F, t.light ? 0xFFC4CADB : 0xFF323D46);
      Ui.round(g, x, cy - 1.5F, w * ff, 3, 1.5F, color);
      float r = active ? 4.5F : 4F;
      Ui.circle(g, x + w * ff, cy, r, 0xFFFFFFFF);
      Ui.border(g, x + w * ff - r, cy - r, r * 2, r * 2, r, 0x33000000);
   }

   /** A pill button with a label (dropdown, keybind, text). */
   public static void pill(final GuiGraphicsExtractor g, final String key, final float x, final float y, final float w, final float h, final String label, final int icon, final boolean hover, final boolean focused) {
      Theme t = Theme.cur();
      float hv = Anim.hover(key + ":pill", hover || focused);
      Ui.round(g, x, y, w, h, 4, t.component);
      if (hv > 0) Ui.round(g, x, y, w, h, 4, Theme.hover(hv));
      Ui.border(g, x, y, w, h, 4, focused ? Theme.accent() : t.border);
      float iconW = icon >= 0 ? 9 : 0;
      String l = Ui.ellipsize(label, w - 10 - iconW, 7, Ui.REGULAR);
      Ui.textMid(g, l, x + 5, y + h / 2, 7, Ui.REGULAR, t.text);
      if (icon >= 0) Ui.icon(g, icon, x + w - 4 - 7, y + (h - 7) / 2, 7, t.text2);
   }

   /** Colour swatch with a checkerboard behind translucent colours. */
   public static void swatch(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final int color, final boolean hover) {
      Theme t = Theme.cur();
      Ui.round(g, x, y, w, h, 3, 0xFFFFFFFF);
      float c = h / 2;
      for (float yy = 0; yy < h; yy += c) {
         for (float xx = 0; xx < w; xx += c) {
            if (((int)(xx / c) + (int)(yy / c)) % 2 == 0) Ui.rect(g, x + xx, y + yy, Math.min(c, w - xx), Math.min(c, h - yy), 0xFFCCCCCC);
         }
      }
      Ui.round(g, x, y, w, h, 3, color);
      Ui.border(g, x, y, w, h, 3, hover ? Theme.accent() : t.border);
   }

   // ------------------------------------------------------------------------------ colour maths

   public static int hsv(final float h, final float s, final float v, final int alpha) {
      float hh = (h % 1 + 1) % 1 * 6;
      int i = (int)Math.floor(hh);
      float f = hh - i;
      float p = v * (1 - s), q = v * (1 - s * f), u = v * (1 - s * (1 - f));
      float r, gg, b;
      switch (i) {
         case 0: r = v; gg = u; b = p; break;
         case 1: r = q; gg = v; b = p; break;
         case 2: r = p; gg = v; b = u; break;
         case 3: r = p; gg = q; b = v; break;
         case 4: r = u; gg = p; b = v; break;
         default: r = v; gg = p; b = q;
      }
      return (alpha & 255) << 24 | Math.round(r * 255) << 16 | Math.round(gg * 255) << 8 | Math.round(b * 255);
   }

   /** {h, s, v} of an ARGB colour. */
   public static float[] toHsv(final int argb) {
      float r = (argb >> 16 & 255) / 255F, gg = (argb >> 8 & 255) / 255F, b = (argb & 255) / 255F;
      float max = Math.max(r, Math.max(gg, b)), min = Math.min(r, Math.min(gg, b)), d = max - min;
      float h = 0;
      if (d > 0) {
         if (max == r) h = ((gg - b) / d) % 6;
         else if (max == gg) h = (b - r) / d + 2;
         else h = (r - gg) / d + 4;
         h /= 6;
         if (h < 0) h += 1;
      }
      return new float[]{h, max == 0 ? 0 : d / max, max};
   }

   public static String hex(final int argb) {
      String s = Integer.toHexString(argb).toUpperCase();
      while (s.length() < 8) s = "0" + s;
      return "#" + s;
   }
}

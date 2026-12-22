package eagler.oneclient.gui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * OneClient's drawing toolkit. Everything is drawn in physical pixels (the pose is scaled by
 * 1/guiScale), so the pre-rendered fonts, corner masks and icons land 1:1 on screen pixels and
 * stay sharp at every GUI scale. Coordinates passed in are normal GUI coordinates (floats).
 */
public final class Ui {
   public static final int REGULAR = 0;
   public static final int SEMIBOLD = 1;
   public static final int BRAND = 2;

   private static final String[] FONT_IDS = {"inter", "inter_semibold", "outfit"};
   private static final int[][] SIZES = {UiAssets.INTER_SIZES, UiAssets.INTER_SEMIBOLD_SIZES, UiAssets.OUTFIT_SIZES};
   private static final int[][] LINES = {UiAssets.INTER_LINE, UiAssets.INTER_SEMIBOLD_LINE, UiAssets.OUTFIT_LINE};
   private static final int[][] ASCENTS = {UiAssets.INTER_ASCENT, UiAssets.INTER_SEMIBOLD_ASCENT, UiAssets.OUTFIT_ASCENT};
   private static final FontDescription[][] DESCS = new FontDescription[3][];
   private static final Map<String, Component> TEXT_CACHE = new HashMap<>();
   private static final Identifier CORNERS_FILL = Identifier.withDefaultNamespace("textures/oneclient/corners_fill.png");
   private static final Identifier CORNERS_RING = Identifier.withDefaultNamespace("textures/oneclient/corners_ring.png");
   private static final int CORNER_TEX_W = UiAssets.MAX_RADIUS * (UiAssets.MAX_RADIUS + 1) / 2;
   private static final int CORNER_TEX_H = UiAssets.MAX_RADIUS * 4;
   public static final Identifier OVERLAY = Identifier.withDefaultNamespace("textures/oneclient/menu_overlay.png");
   public static final Identifier CARD_GLOW = Identifier.withDefaultNamespace("textures/oneclient/card_glow.png");

   /** Multiplies the alpha of everything drawn (screen fade-in). */
   public static float alpha = 1.0F;

   public static final int TL = 1;
   public static final int TR = 2;
   public static final int BL = 4;
   public static final int BR = 8;
   public static final int ALL = 15;

   private Ui() {
   }

   public static int gs() {
      return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
   }

   private static int a(final int color) {
      if (alpha >= 1.0F) return color;
      return Math.round((color >>> 24) * Math.max(0, alpha)) << 24 | color & 0xFFFFFF;
   }

   private static void begin(final GuiGraphicsExtractor g) {
      float inv = 1.0F / gs();
      g.pose().pushMatrix();
      g.pose().scale(inv, inv);
   }

   private static void end(final GuiGraphicsExtractor g) {
      g.pose().popMatrix();
   }

   private static int p(final float v) {
      return Math.round(v * gs());
   }

   // ------------------------------------------------------------------------------- text

   private static int bucket(final int weight, final float phys) {
      int[] s = SIZES[weight];
      int best = 0;
      float bestD = Float.MAX_VALUE;
      for (int i = 0; i < s.length; i++) {
         float d = Math.abs(s[i] - phys);
         if (d < bestD) {
            bestD = d;
            best = i;
         }
      }
      return best;
   }

   private static FontDescription desc(final int weight, final int bi) {
      if (DESCS[weight] == null) DESCS[weight] = new FontDescription[SIZES[weight].length];
      FontDescription d = DESCS[weight][bi];
      if (d == null) {
         d = new FontDescription.Resource(Identifier.withDefaultNamespace("oneclient/" + FONT_IDS[weight] + "_" + SIZES[weight][bi]));
         DESCS[weight][bi] = d;
      }
      return d;
   }

   private static Component comp(final int weight, final int bi, final String s) {
      String key = weight * 100 + bi + ":" + s;
      Component c = TEXT_CACHE.get(key);
      if (c == null) {
         if (TEXT_CACHE.size() > 2048) TEXT_CACHE.clear();
         final FontDescription d = desc(weight, bi);
         MutableComponent m = Component.literal(s);
         c = m.withStyle(Style.EMPTY.withFont(d));
         TEXT_CACHE.put(key, c);
      }
      return c;
   }

   /** Width in GUI pixels of {@code s} at font size {@code size} (GUI pixels). */
   public static float width(final String s, final float size, final int weight) {
      if (s == null || s.isEmpty()) return 0;
      int g = gs();
      float phys = size * g;
      int bi = bucket(weight, phys);
      float k = phys / SIZES[weight][bi];
      return Minecraft.getInstance().font.width(comp(weight, bi, s)) * k / g;
   }

   /** Line height in GUI pixels. */
   public static float lineHeight(final float size, final int weight) {
      int g = gs();
      float phys = size * g;
      int bi = bucket(weight, phys);
      return LINES[weight][bi] * (phys / SIZES[weight][bi]) / g;
   }

   /** Draws text with its line box's top-left at (x, y). */
   public static void text(final GuiGraphicsExtractor g, final String s, final float x, final float y, final float size, final int weight, final int color) {
      text(g, s, x, y, size, weight, color, false);
   }

   public static void text(final GuiGraphicsExtractor g, final String s, final float x, final float y, final float size, final int weight, final int color, final boolean shadow) {
      if (s == null || s.isEmpty() || (a(color) >>> 24) < 4) return;
      int gsc = gs();
      float phys = size * gsc;
      int bi = bucket(weight, phys);
      float k = phys / SIZES[weight][bi];
      begin(g);
      g.pose().translate((float)Math.round(x * gsc), (float)Math.round(y * gsc));
      if (Math.abs(k - 1.0F) > 0.01F) g.pose().scale(k, k);
      g.text(Minecraft.getInstance().font, comp(weight, bi, s), 0, 0, a(color), shadow);
      end(g);
   }

   /** Text vertically centred on cy. */
   public static void textMid(final GuiGraphicsExtractor g, final String s, final float x, final float cy, final float size, final int weight, final int color) {
      text(g, s, x, cy - capCenter(size, weight), size, weight, color, false);
   }

   public static void textCenter(final GuiGraphicsExtractor g, final String s, final float cx, final float cy, final float size, final int weight, final int color) {
      text(g, s, cx - width(s, size, weight) / 2, cy - capCenter(size, weight), size, weight, color, false);
   }

   public static void textRight(final GuiGraphicsExtractor g, final String s, final float right, final float cy, final float size, final int weight, final int color) {
      text(g, s, right - width(s, size, weight), cy - capCenter(size, weight), size, weight, color, false);
   }

   /** Distance from the line-box top to the visual middle of capital letters. */
   private static float capCenter(final float size, final int weight) {
      int g = gs();
      float phys = size * g;
      int bi = bucket(weight, phys);
      float k = phys / SIZES[weight][bi];
      int asc = ASCENTS[weight][bi];
      return (asc - SIZES[weight][bi] * 0.36F) * k / g;
   }

   /** Letter-spaced text (the ONECLIENT wordmark). {@code tracking} is in em. */
   public static float tracked(final GuiGraphicsExtractor g, final String s, final float x, final float y, final float size, final int weight, final int color, final float tracking) {
      float cx = x;
      for (int i = 0; i < s.length(); i++) {
         String ch = s.substring(i, i + 1);
         if (g != null) text(g, ch, cx, y, size, weight, color, false);
         cx += width(ch, size, weight) + tracking * size;
      }
      return cx - x - tracking * size;
   }

   public static String ellipsize(final String s, final float maxW, final float size, final int weight) {
      if (width(s, size, weight) <= maxW) return s;
      int end = s.length();
      while (end > 0 && width(s.substring(0, end) + "...", size, weight) > maxW) end--;
      return s.substring(0, end) + "...";
   }

   // ------------------------------------------------------------------------------- shapes

   public static void rect(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final int color) {
      if (w <= 0 || h <= 0) return;
      begin(g);
      g.fill(p(x), p(y), p(x + w), p(y + h), a(color));
      end(g);
   }

   public static void round(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final float r, final int color) {
      round(g, x, y, w, h, r, color, ALL);
   }

   /** Anti-aliased rounded rectangle; {@code corners} picks which corners are rounded. */
   public static void round(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final float r, final int color, final int corners) {
      if (w <= 0 || h <= 0 || (a(color) >>> 24) == 0) return;
      begin(g);
      int x0 = p(x), y0 = p(y), x1 = p(x + w), y1 = p(y + h);
      int R = Math.min(Math.min(p(r), UiAssets.MAX_RADIUS), Math.min((x1 - x0) / 2, (y1 - y0) / 2));
      int c = a(color);
      if (R <= 0) {
         g.fill(x0, y0, x1, y1, c);
      } else {
         g.fill(x0, y0 + R, x1, y1 - R, c);
         g.fill(x0 + R, y0, x1 - R, y0 + R, c);
         g.fill(x0 + R, y1 - R, x1 - R, y1, c);
         corner(g, CORNERS_FILL, x0, y0, R, 0, (corners & TL) != 0, c);
         corner(g, CORNERS_FILL, x1 - R, y0, R, 1, (corners & TR) != 0, c);
         corner(g, CORNERS_FILL, x0, y1 - R, R, 2, (corners & BL) != 0, c);
         corner(g, CORNERS_FILL, x1 - R, y1 - R, R, 3, (corners & BR) != 0, c);
      }
      end(g);
   }

   private static void corner(final GuiGraphicsExtractor g, final Identifier tex, final int x, final int y, final int R, final int orient, final boolean rounded, final int c) {
      if (!rounded) {
         if (tex == CORNERS_FILL) g.fill(x, y, x + R, y + R, c);
         return;
      }
      int u = R * (R - 1) / 2;
      int v = orient * UiAssets.MAX_RADIUS;
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, (float)u, (float)v, R, R, CORNER_TEX_W, CORNER_TEX_H, c);
   }

   /** One physical pixel rounded border. */
   public static void border(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final float r, final int color) {
      border(g, x, y, w, h, r, color, ALL);
   }

   public static void border(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h, final float r, final int color, final int corners) {
      if (w <= 0 || h <= 0 || (a(color) >>> 24) == 0) return;
      begin(g);
      int x0 = p(x), y0 = p(y), x1 = p(x + w), y1 = p(y + h);
      int R = Math.min(Math.min(p(r), UiAssets.MAX_RADIUS), Math.min((x1 - x0) / 2, (y1 - y0) / 2));
      int c = a(color);
      int rt = (corners & TL) != 0 ? R : 0, rr = (corners & TR) != 0 ? R : 0, rb = (corners & BL) != 0 ? R : 0, rbr = (corners & BR) != 0 ? R : 0;
      g.fill(x0 + rt, y0, x1 - rr, y0 + 1, c);
      g.fill(x0 + rb, y1 - 1, x1 - rbr, y1, c);
      g.fill(x0, y0 + rt, x0 + 1, y1 - rb, c);
      g.fill(x1 - 1, y0 + rr, x1, y1 - rbr, c);
      if (rt > 0) corner(g, CORNERS_RING, x0, y0, R, 0, true, c);
      if (rr > 0) corner(g, CORNERS_RING, x1 - R, y0, R, 1, true, c);
      if (rb > 0) corner(g, CORNERS_RING, x0, y1 - R, R, 2, true, c);
      if (rbr > 0) corner(g, CORNERS_RING, x1 - R, y1 - R, R, 3, true, c);
      end(g);
   }

   /** Circle (a fully rounded square). */
   public static void circle(final GuiGraphicsExtractor g, final float cx, final float cy, final float radius, final int color) {
      round(g, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
   }

   // ------------------------------------------------------------------------------- images

   private static int iconBucket(final int phys) {
      int[] s = UiAssets.ICON_SIZES;
      int best = s[0];
      for (int v : s) if (Math.abs(v - phys) < Math.abs(best - phys)) best = v;
      return best;
   }

   /** One icon from the atlas (see UiAssets.ICON_*), tinted with color. */
   public static void icon(final GuiGraphicsExtractor g, final int icon, final float x, final float y, final float size, final int color) {
      int phys = Math.max(1, p(size));
      int b = iconBucket(phys);
      Identifier tex = Identifier.withDefaultNamespace("textures/oneclient/icons_" + b + ".png");
      begin(g);
      int px = p(x) + (phys - phys) / 2;
      g.blit(RenderPipelines.GUI_TEXTURED, tex, px, p(y), (float)(icon * b), 0.0F, phys, phys, b, b, UiAssets.ICON_COUNT * b, b, a(color));
      end(g);
   }

   public static void logo(final GuiGraphicsExtractor g, final float x, final float y, final float size, final int color) {
      int phys = Math.max(1, p(size));
      int[] s = UiAssets.LOGO_SIZES;
      int b = s[0];
      for (int v : s) if (Math.abs(v - phys) < Math.abs(b - phys)) b = v;
      Identifier tex = Identifier.withDefaultNamespace("textures/oneclient/logo_" + b + ".png");
      begin(g);
      g.blit(RenderPipelines.GUI_TEXTURED, tex, p(x), p(y), 0.0F, 0.0F, phys, phys, b, b, b, b, a(color));
      end(g);
   }

   /** A whole texture stretched over the rectangle. */
   public static void image(final GuiGraphicsExtractor g, final Identifier tex, final float x, final float y, final float w, final float h, final int texW, final int texH, final int color) {
      begin(g);
      int x0 = p(x), y0 = p(y);
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0, 0.0F, 0.0F, p(x + w) - x0, p(y + h) - y0, texW, texH, texW, texH, a(color));
      end(g);
   }

   // ------------------------------------------------------------------------------- misc

   public static boolean in(final double mx, final double my, final float x, final float y, final float w, final float h) {
      return mx >= x && my >= y && mx < x + w && my < y + h;
   }

   public static void scissor(final GuiGraphicsExtractor g, final float x, final float y, final float w, final float h) {
      g.enableScissor((int)Math.floor(x), (int)Math.floor(y), (int)Math.ceil(x + w), (int)Math.ceil(y + h));
   }

   public static void click() {
      try {
         if (eagler.oneclient.OneClient.core == null || eagler.oneclient.OneClient.core.menuSounds.get()) {
            AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
         }
      } catch (Throwable ignored) {
      }
   }
}

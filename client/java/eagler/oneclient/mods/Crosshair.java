package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;

/** PolyCrosshair: a custom crosshair drawn from shapes. */
public final class Crosshair extends Module {
   public final Setting.Choice style;
   public final Setting.Slider size;
   public final Setting.Slider gap;
   public final Setting.Slider thickness;
   public final Setting.Color color;
   public final Setting.Bool outline;
   public final Setting.Color outlineColor;
   public final Setting.Bool centerDot;
   public final Setting.Bool entityColor;
   public final Setting.Color entityHighlight;
   public final Setting.Bool thirdPerson;

   public Crosshair() {
      super("polycrosshair", "PolyCrosshair", "Replace the crosshair with your own design.", Category.PVP, "PolyCrosshair", false);
      this.style = this.add(new Setting.Choice("style", "Style", "Shape of the crosshair.", 0, "Cross", "Dot", "Circle", "Square", "X", "T"));
      this.size = this.add(new Setting.Slider("size", "Size", "Length of each arm.", 1, 15, 1, 5, "px"));
      this.gap = this.add(new Setting.Slider("gap", "Gap", "Space in the middle.", 0, 10, 1, 2, "px"));
      this.thickness = this.add(new Setting.Slider("thickness", "Thickness", "", 1, 5, 1, 1, "px"));
      this.color = this.add(new Setting.Color("color", "Color", "", 0xFFFFFFFF));
      this.outline = this.add(new Setting.Bool("outline", "Outline", "Dark border for visibility.", true));
      this.outlineColor = this.add(new Setting.Color("outline_color", "Outline Color", "", 0xAA000000));
      this.centerDot = this.add(new Setting.Bool("dot", "Center Dot", "", false));
      this.entityColor = this.add(new Setting.Bool("entity_color", "Highlight on Entity", "Change colour while aiming at a mob or player.", true));
      this.entityHighlight = this.add(new Setting.Color("entity_highlight", "Highlight Color", "", 0xFFFF4040));
      this.thirdPerson = this.add(new Setting.Bool("third_person", "Show in Third Person", "", false));
   }

   /** Returns true when the vanilla crosshair should not be drawn. */
   public boolean render(final GuiGraphicsExtractor g, final Minecraft mc) {
      if (mc.player == null) return false;
      if (!mc.options.getCameraType().isFirstPerson() && !this.thirdPerson.get()) return true;
      g.nextStratum();
      int cx = g.guiWidth() / 2;
      int cy = g.guiHeight() / 2;
      int col = this.color.get();
      if (this.entityColor.get() && mc.crosshairPickEntity instanceof LivingEntity && mc.crosshairPickEntity.isAlive()) col = this.entityHighlight.get();
      int s = this.size.getI();
      int gp = this.gap.getI();
      int t = this.thickness.getI();
      if (this.outline.get()) this.shape(g, cx, cy, s, gp, t, this.outlineColor.get(), 1);
      this.shape(g, cx, cy, s, gp, t, col, 0);
      if (this.centerDot.get() && this.style.get() != 1) this.box(g, cx, cy, t, col, 0, this.outline.get() ? this.outlineColor.get() : 0);
      return true;
   }

   private void box(final GuiGraphicsExtractor g, final int cx, final int cy, final int t, final int col, final int grow, final int outlineCol) {
      int h0 = t / 2;
      if (outlineCol != 0) g.fill(cx - h0 - 1, cy - h0 - 1, cx - h0 + t + 1, cy - h0 + t + 1, outlineCol);
      g.fill(cx - h0 - grow, cy - h0 - grow, cx - h0 + t + grow, cy - h0 + t + grow, col);
   }

   /** grow = 1 draws the outline pass one pixel bigger on every side. */
   private void shape(final GuiGraphicsExtractor g, final int cx, final int cy, final int s, final int gp, final int t, final int col, final int grow) {
      int h0 = t / 2;
      int lo = cy - h0;
      int hi = lo + t;
      int le = cx - h0;
      int ri = le + t;
      switch (this.style.get()) {
         case 1: // dot
            g.fill(le - 1 - grow, lo - 1 - grow, ri + 1 + grow, hi + 1 + grow, col);
            break;
         case 2: { // circle
            int r = gp + s / 2 + 1;
            for (int a = 0; a < 360; a += 6) {
               double rad = Math.toRadians(a);
               int px = cx + (int)Math.round(Math.cos(rad) * r);
               int py = cy + (int)Math.round(Math.sin(rad) * r);
               g.fill(px - h0 - grow, py - h0 - grow, px - h0 + t + grow, py - h0 + t + grow, col);
            }
            break;
         }
         case 3: { // square
            int r = gp + s;
            g.fill(cx - r - grow, cy - r - grow, cx + r + 1 + grow, cy - r + t + grow, col);
            g.fill(cx - r - grow, cy + r + 1 - t - grow, cx + r + 1 + grow, cy + r + 1 + grow, col);
            g.fill(cx - r - grow, cy - r - grow, cx - r + t + grow, cy + r + 1 + grow, col);
            g.fill(cx + r + 1 - t - grow, cy - r - grow, cx + r + 1 + grow, cy + r + 1 + grow, col);
            break;
         }
         case 4: // X
            for (int i = gp; i < gp + s; i++) {
               int[][] d = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
               for (int[] v : d) {
                  int px = cx + v[0] * i;
                  int py = cy + v[1] * i;
                  g.fill(px - h0 - grow, py - h0 - grow, px - h0 + t + grow, py - h0 + t + grow, col);
               }
            }
            break;
         default: { // cross, T (no top arm)
            boolean top = this.style.get() != 5;
            g.fill(cx - gp - s - grow, lo - grow, cx - gp + grow, hi + grow, col);
            g.fill(cx + gp + 1 - grow, lo - grow, cx + gp + 1 + s + grow, hi + grow, col);
            if (top) g.fill(le - grow, cy - gp - s - grow, ri + grow, cy - gp + grow, col);
            g.fill(le - grow, cy + gp + 1 - grow, ri + grow, cy + gp + 1 + s + grow, col);
         }
      }
   }
}

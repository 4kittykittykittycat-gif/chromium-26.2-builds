package eagler.oneclient.gui;

import eagler.oneclient.config.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** OneConfig colour picker: saturation/value square, hue and alpha bars, hex field, swatches. */
public final class ColorPickerPopup implements Popup {
   private static final float W = 150;
   private static final float H = 152;
   private static final int[] SWATCHES = {0xFFFFFFFF, 0xFF000000, 0xFFE5484D, 0xFFF76B15, 0xFFFFC53D, 0xFF46A758, 0xFF12A594, 0xFF0090FF, 0xFF405DFF, 0xFF8E4EC6, 0xFFE93D82, 0xFF8B8D98};
   private final Setting.Color setting;
   private final float x;
   private final float y;
   private float hue;
   private float sat;
   private float val;
   private int alpha;
   private int dragging = -1;
   private String hexText;
   private boolean editingHex;

   public ColorPickerPopup(final Setting.Color setting, final float anchorX, final float anchorY, final int screenW, final int screenH) {
      this.setting = setting;
      this.x = Math.max(4, Math.min(screenW - W - 4, anchorX - W));
      this.y = anchorY + H > screenH - 4 ? Math.max(4, anchorY - H - 20) : anchorY;
      float[] hsv = Controls.toHsv(setting.get());
      this.hue = hsv[0];
      this.sat = hsv[1];
      this.val = hsv[2];
      this.alpha = setting.get() >>> 24;
      this.hexText = Controls.hex(setting.get());
   }

   private float sqX() { return this.x + 8; }
   private float sqY() { return this.y + 8; }
   private float sqW() { return W - 40; }
   private float sqH() { return 86; }
   private float hueX() { return this.x + W - 26; }
   private float alphaY() { return this.sqY() + this.sqH() + 6; }

   private void apply() {
      int c = Controls.hsv(this.hue, this.sat, this.val, this.alpha);
      this.setting.set(c);
      if (!this.editingHex) this.hexText = Controls.hex(c);
   }

   @Override
   public void render(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      g.nextStratum();
      Ui.round(g, this.x + 1, this.y + 2, W, H, 6, 0x40000000);
      Ui.round(g, this.x, this.y, W, H, 6, t.popup);
      Ui.border(g, this.x, this.y, W, H, 6, t.border);
      // saturation / value square: columns white->hue, then a vertical transparent->black gradient
      float sx = this.sqX(), sy = this.sqY(), sw = this.sqW(), sh = this.sqH();
      int cols = 48;
      for (int i = 0; i < cols; i++) {
         float f = (i + 0.5F) / cols;
         Ui.rect(g, sx + sw * i / cols, sy, sw / cols + 0.5F, sh, Controls.hsv(this.hue, f, 1, 255));
      }
      g.fillGradient((int)sx, (int)sy, (int)(sx + sw), (int)(sy + sh), 0x00000000, 0xFF000000);
      Ui.border(g, sx, sy, sw, sh, 3, t.border);
      Ui.circle(g, sx + this.sat * sw, sy + (1 - this.val) * sh, 3.5F, 0xFFFFFFFF);
      Ui.circle(g, sx + this.sat * sw, sy + (1 - this.val) * sh, 2.5F, Controls.hsv(this.hue, this.sat, this.val, 255));
      // hue bar
      float hx = this.hueX();
      int steps = 60;
      for (int i = 0; i < steps; i++) Ui.rect(g, hx, sy + sh * i / steps, 10, sh / steps + 0.5F, Controls.hsv((float)i / steps, 1, 1, 255));
      Ui.border(g, hx, sy, 10, sh, 2, t.border);
      Ui.round(g, hx - 1, sy + this.hue * sh - 1.5F, 12, 3, 1.5F, 0xFFFFFFFF);
      // alpha bar
      float ay = this.alphaY();
      int rgb = Controls.hsv(this.hue, this.sat, this.val, 255) & 0xFFFFFF;
      for (int i = 0; i < 24; i++) Ui.rect(g, sx + (W - 16) * i / 24, ay, (W - 16) / 24 + 0.5F, 8, i % 2 == 0 ? 0xFFFFFFFF : 0xFFCCCCCC);
      for (int i = 0; i < steps; i++) Ui.rect(g, sx + (W - 16) * i / steps, ay, (W - 16) / steps + 0.5F, 8, (int)(255F * i / steps) << 24 | rgb);
      Ui.border(g, sx, ay, W - 16, 8, 2, t.border);
      Ui.round(g, sx + (W - 16) * this.alpha / 255F - 1.5F, ay - 1, 3, 10, 1.5F, 0xFFFFFFFF);
      // hex field + swatches
      float fy = ay + 13;
      Controls.pill(g, "cp:hex", sx, fy, 70, 13, this.hexText + (this.editingHex && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : ""), -1, Ui.in(mx, my, sx, fy, 70, 13), this.editingHex);
      float swx = sx + 76;
      for (int i = 0; i < 6; i++) {
         Controls.swatch(g, swx + i * 10.5F, fy + 1, 9, 5, SWATCHES[i], false);
         Controls.swatch(g, swx + i * 10.5F, fy + 7.5F, 9, 5, SWATCHES[i + 6], false);
      }
   }

   @Override
   public boolean click(final double mx, final double my, final int button) {
      if (!Ui.in(mx, my, this.x, this.y, W, H)) return false;
      this.editingHex = false;
      float fy = this.alphaY() + 13;
      if (Ui.in(mx, my, this.sqX(), fy, 70, 13)) {
         this.editingHex = true;
         this.hexText = "";
         return true;
      }
      float swx = this.sqX() + 76;
      for (int i = 0; i < 12; i++) {
         float cx = swx + (i % 6) * 10.5F;
         float cy = fy + 1 + (i / 6) * 6.5F;
         if (Ui.in(mx, my, cx, cy, 9, 5)) {
            int c = SWATCHES[i];
            float[] hsv = Controls.toHsv(c);
            this.hue = hsv[0];
            this.sat = hsv[1];
            this.val = hsv[2];
            this.apply();
            return true;
         }
      }
      if (Ui.in(mx, my, this.sqX(), this.sqY(), this.sqW(), this.sqH())) this.dragging = 0;
      else if (Ui.in(mx, my, this.hueX() - 2, this.sqY(), 14, this.sqH())) this.dragging = 1;
      else if (Ui.in(mx, my, this.sqX(), this.alphaY() - 2, W - 16, 12)) this.dragging = 2;
      this.drag(mx, my);
      return true;
   }

   @Override
   public void drag(final double mx, final double my) {
      if (this.dragging < 0) return;
      if (this.dragging == 0) {
         this.sat = clamp((float)((mx - this.sqX()) / this.sqW()));
         this.val = 1 - clamp((float)((my - this.sqY()) / this.sqH()));
      } else if (this.dragging == 1) {
         this.hue = clamp((float)((my - this.sqY()) / this.sqH()));
      } else {
         this.alpha = Math.round(255 * clamp((float)((mx - this.sqX()) / (W - 16))));
      }
      this.apply();
   }

   @Override
   public void release() {
      this.dragging = -1;
   }

   private static float clamp(final float v) {
      return v < 0 ? 0 : v > 1 ? 1 : v;
   }

   @Override
   public boolean key(final KeyEvent event) {
      if (!this.editingHex) return false;
      if (event.key() == 259 && !this.hexText.isEmpty()) {
         this.hexText = this.hexText.substring(0, this.hexText.length() - 1);
      } else if (event.isConfirmation() || event.isEscape()) {
         String h = this.hexText.startsWith("#") ? this.hexText.substring(1) : this.hexText;
         try {
            if (h.length() == 6) h = "FF" + h;
            if (h.length() == 8) {
               int c = (int)Long.parseLong(h, 16);
               float[] hsv = Controls.toHsv(c);
               this.hue = hsv[0];
               this.sat = hsv[1];
               this.val = hsv[2];
               this.alpha = c >>> 24;
            }
         } catch (NumberFormatException ignored) {
         }
         this.editingHex = false;
         this.apply();
      }
      return true;
   }

   @Override
   public boolean chr(final CharacterEvent event) {
      if (!this.editingHex) return false;
      String c = event.codepointAsString();
      if (this.hexText.length() < 9 && c.matches("[#0-9a-fA-F]")) this.hexText += c.toUpperCase();
      return true;
   }
}

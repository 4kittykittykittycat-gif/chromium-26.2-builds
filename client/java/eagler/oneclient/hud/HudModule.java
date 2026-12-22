package eagler.oneclient.hud;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A movable HUD element (the EvergreenHUD / OneConfig HUD model). Each element is anchored to one
 * of nine points of the screen (picked automatically from where you drop it) with a pixel offset,
 * so it keeps its distance from the nearest edge when the window or GUI scale changes.
 */
public abstract class HudModule extends Module {
   public final Setting.Choice anchorX;
   public final Setting.Choice anchorY;
   public final Setting.Slider offX;
   public final Setting.Slider offY;
   public final Setting.Slider scale;
   public final Setting.Bool background;
   public final Setting.Color bgColor;
   public final Setting.Slider bgRadius;
   /** Set after the first draw failure so it is only logged once. */
   public boolean drawFailed;
   public final Setting.Color textColor;
   public final Setting.Bool shadow;

   /** Size of the last rendered frame, in unscaled GUI pixels. */
   public int lastW = 40;
   public int lastH = 10;

   protected HudModule(final String id, final String name, final String description, final String origin, final boolean on, final double defX, final double defY) {
      super(id, name, description, Category.HUD, origin, on);
      int ax = defX < 0.34 ? 0 : defX > 0.66 ? 2 : 1;
      int ay = defY < 0.34 ? 0 : defY > 0.66 ? 2 : 1;
      double ox = ax == 0 ? defX * 427 : ax == 2 ? -(1 - defX) * 427 : (defX - 0.5) * 427;
      double oy = ay == 0 ? defY * 240 : ay == 2 ? -(1 - defY) * 240 : (defY - 0.5) * 240;
      this.anchorX = this.add(new Setting.Choice("anchor_x", "Anchor X", "", ax, "Left", "Center", "Right")).hide();
      this.anchorY = this.add(new Setting.Choice("anchor_y", "Anchor Y", "", ay, "Top", "Middle", "Bottom")).hide();
      this.offX = this.add(new Setting.Slider("off_x", "Offset X", "", -8192, 8192, 0, Math.round(ox), "")).hide();
      this.offY = this.add(new Setting.Slider("off_y", "Offset Y", "", -8192, 8192, 0, Math.round(oy), "")).hide();
      this.scale = this.add(new Setting.Slider("scale", "Scale", "Size of this element.", 0.5, 3.0, 0.05, 1.0, "x")).in("Appearance");
      this.background = this.add(new Setting.Bool("background", "Background", "Draw a box behind the element.", true)).in("Appearance");
      this.bgColor = this.add(new Setting.Color("bg_color", "Background Color", "", 0x66000000)).in("Appearance");
      this.bgRadius = this.add(new Setting.Slider("bg_radius", "Corner Radius", "Rounded background corners.", 0, 8, 0.5, 2, "px")).in("Appearance");
      this.textColor = this.add(new Setting.Color("text_color", "Text Color", "", 0xFFFFFFFF)).in("Appearance");
      this.shadow = this.add(new Setting.Bool("shadow", "Text Shadow", "", true)).in("Appearance");
   }

   /** Whether to draw this frame (e.g. armor HUD with no armor). The editor always draws. */
   public boolean shouldRender(final Minecraft mc) {
      return true;
   }

   /**
    * Draw at (0,0) in element space and return the size used as {@code (w << 16) | h}.
    * {@code preview} is true inside the HUD editor (show sample data when the real data is missing).
    */
   public abstract int draw(GuiGraphicsExtractor g, Minecraft mc, boolean preview);

   public static int size(final int w, final int h) {
      return (Math.max(1, w) & 0xFFFF) << 16 | Math.max(1, h) & 0xFFFF;
   }

   /** Background box using the element's settings (rounded when Corner Radius > 0). */
   protected void box(final GuiGraphicsExtractor g, final int w, final int h) {
      if (!this.background.get()) return;
      float r = (float)this.bgRadius.get();
      if (r <= 0) g.fill(0, 0, w, h, this.bgColor.get());
      else eagler.oneclient.gui.Ui.round(g, 0, 0, w, h, r, this.bgColor.get());
   }

   public float scaleF() {
      return (float)this.scale.get();
   }

   public int scaledW() {
      return Math.round(this.lastW * this.scaleF());
   }

   public int scaledH() {
      return Math.round(this.lastH * this.scaleF());
   }

   private static int base(final int anchor, final int screen, final int size) {
      return anchor == 0 ? 0 : anchor == 1 ? (screen - size) / 2 : screen - size;
   }

   public int screenX(final int guiW) {
      int w = this.scaledW();
      int x = base(this.anchorX.get(), guiW, w) + (int)Math.round(this.offX.get());
      return Math.max(0, Math.min(Math.max(0, guiW - w), x));
   }

   public int screenY(final int guiH) {
      int h = this.scaledH();
      int y = base(this.anchorY.get(), guiH, h) + (int)Math.round(this.offY.get());
      return Math.max(0, Math.min(Math.max(0, guiH - h), y));
   }

   /** Place the element's top-left at (x, y) and re-pick the anchor from where it now sits. */
   public void moveTo(final int x, final int y, final int guiW, final int guiH) {
      int w = this.scaledW();
      int h = this.scaledH();
      float cx = x + w / 2.0F;
      float cy = y + h / 2.0F;
      int ax = cx < guiW / 3.0F ? 0 : cx > guiW * 2 / 3.0F ? 2 : 1;
      int ay = cy < guiH / 3.0F ? 0 : cy > guiH * 2 / 3.0F ? 2 : 1;
      this.anchorX.set(ax);
      this.anchorY.set(ay);
      this.offX.set(x - base(ax, guiW, w));
      this.offY.set(y - base(ay, guiH, h));
   }

   public String anchorName() {
      String[] v = {"Top", "Middle", "Bottom"};
      String[] hz = {"Left", "Center", "Right"};
      int ax = this.anchorX.get();
      int ay = this.anchorY.get();
      if (ax == 1 && ay == 1) return "Center";
      return v[ay] + " " + hz[ax];
   }
}

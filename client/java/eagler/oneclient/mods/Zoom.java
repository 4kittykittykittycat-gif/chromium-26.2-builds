package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;

/** Zoomify: hold (or toggle) a key to zoom, scroll to zoom further, smooth transitions. */
public final class Zoom extends Module {
   public final Setting.Key key;
   public final Setting.Choice mode;
   public final Setting.Slider level;
   public final Setting.Bool scrollZoom;
   public final Setting.Bool smooth;
   public final Setting.Bool reduceSensitivity;
   public final Setting.Bool cinematic;
   private boolean toggled;
   private double scrollMul = 1.0;
   private double current = 1.0;
   private long lastNanos;
   private boolean cinematicApplied;
   private boolean cinematicPrev;

   public Zoom() {
      super("zoomify", "Zoomify", "Zoom in with a key, scroll to zoom further.", Category.QOL, "Zoomify", true);
      this.key = this.add(new Setting.Key("key", "Zoom Key", "", 67));
      this.mode = this.add(new Setting.Choice("mode", "Mode", "Hold the key, or press once to toggle.", 0, "Hold", "Toggle"));
      this.level = this.add(new Setting.Slider("level", "Zoom Level", "How far the key zooms in.", 1.5, 10, 0.5, 4, "x"));
      this.scrollZoom = this.add(new Setting.Bool("scroll", "Scroll to Zoom", "Mouse wheel changes the zoom while zoomed.", true));
      this.smooth = this.add(new Setting.Bool("smooth", "Smooth Zoom", "Animate zooming in and out.", true));
      this.reduceSensitivity = this.add(new Setting.Bool("sensitivity", "Relative Sensitivity", "Slow the mouse down while zoomed.", true));
      this.cinematic = this.add(new Setting.Bool("cinematic", "Cinematic Camera", "Use the smooth camera while zoomed.", false));
   }

   public boolean active() {
      return this.on() && (this.mode.get() == 0 ? this.key.down : this.toggled);
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (!this.on() || k < 0 || k != this.key.get()) return false;
      if (pressed) {
         if (this.mode.get() == 1) this.toggled = !this.toggled;
         this.scrollMul = 1.0;
      }
      return true;
   }

   @Override
   protected void onDisable() {
      this.toggled = false;
      this.current = 1.0;
      this.restoreCinematic();
   }

   @Override
   public void tick(final Minecraft mc) {
      boolean want = this.cinematic.get() && this.active();
      if (want && !this.cinematicApplied) {
         this.cinematicPrev = mc.options.smoothCamera;
         mc.options.smoothCamera = true;
         this.cinematicApplied = true;
      } else if (!want) {
         this.restoreCinematic();
      }
   }

   private void restoreCinematic() {
      if (this.cinematicApplied) {
         Minecraft.getInstance().options.smoothCamera = this.cinematicPrev;
         this.cinematicApplied = false;
      }
   }

   public float modifyFov(final float fov) {
      long now = System.nanoTime();
      double dt = this.lastNanos == 0 ? 0.016 : Math.min(0.1, (now - this.lastNanos) / 1.0E9);
      this.lastNanos = now;
      double target = this.active() ? this.level.get() * this.scrollMul : 1.0;
      if (this.smooth.get()) {
         this.current += (target - this.current) * Math.min(1.0, dt * 14.0);
         if (Math.abs(target - this.current) < 0.001) this.current = target;
      } else {
         this.current = target;
      }
      return this.current <= 1.0001 ? fov : (float)(fov / this.current);
   }

   public boolean scroll(final double dy) {
      if (!this.active() || !this.scrollZoom.get() || dy == 0) return false;
      this.scrollMul *= dy > 0 ? 1.2 : 1.0 / 1.2;
      double total = this.level.get() * this.scrollMul;
      if (total < 1.0) this.scrollMul = 1.0 / this.level.get();
      if (total > 50.0) this.scrollMul = 50.0 / this.level.get();
      return true;
   }

   public double sensitivityScale() {
      return this.on() && this.reduceSensitivity.get() && this.current > 1.0001 ? 1.0 / this.current : 1.0;
   }
}

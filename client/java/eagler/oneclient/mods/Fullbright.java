package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;

/** Gamma Utils: fullbright and brightness beyond the vanilla slider. */
public final class Fullbright extends Module {
   public final Setting.Choice mode;
   public final Setting.Slider brightness;
   public final Setting.Key key;

   public Fullbright() {
      super("gammautils", "Gamma Utils", "Fullbright and extra brightness.", Category.VISUAL, "Gamma Utils", false);
      this.mode = this.add(new Setting.Choice("mode", "Mode", "Night Vision lights everything evenly.", 0, "Night Vision", "Gamma"));
      this.brightness = this.add(new Setting.Slider("brightness", "Brightness", "Used in Gamma mode.", 100, 1500, 50, 1000, "%"));
      this.key = this.add(new Setting.Key("key", "Toggle Key", "Turns fullbright on and off.", 71));
   }

   public boolean nightVision() {
      return this.mode.get() == 0;
   }

   public float gamma(final float vanilla) {
      return this.mode.get() == 1 ? (float)(this.brightness.get() / 100.0) : vanilla;
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (k < 0 || k != this.key.get()) return false;
      if (pressed) this.enabled.toggle();
      return true;
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** FOV Changer: control how much sprinting, speed and bows change the field of view. */
public final class FovChanger extends Module {
   public final Setting.Bool dynamic;
   public final Setting.Slider intensity;

   public FovChanger() {
      super("fovchanger", "FOV Changer", "Control dynamic FOV from sprinting, speed and bows.", Category.VISUAL, "FOV Changer", false);
      this.dynamic = this.add(new Setting.Bool("dynamic", "Dynamic FOV", "Let movement change the FOV at all.", true));
      this.intensity = this.add(new Setting.Slider("intensity", "Intensity", "", 0, 2, 0.05, 1, "x"));
   }

   public float modifier(final float vanilla) {
      if (!this.dynamic.get()) return 1.0F;
      return 1.0F + (vanilla - 1.0F) * this.intensity.getF();
   }
}

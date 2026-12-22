package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** Better Night Vision: no flashing when night vision runs out. */
public final class BetterNightVision extends Module {
   public final Setting.Choice mode;

   public BetterNightVision() {
      super("betternightvision", "Better Night Vision", "No flashing when night vision is about to end.", Category.VISUAL, "Better Night Vision", true);
      this.mode = this.add(new Setting.Choice("mode", "Ending", "", 0, "Fade Out", "Stay Bright"));
   }

   public float scale(final int duration, final float a) {
      if (this.mode.get() == 1) return 1.0F;
      return Math.max(0.0F, Math.min(1.0F, (duration - a) / 200.0F));
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** BehindYou: keys that jump straight to the front or back third-person view. */
public final class BehindYou extends Module {
   public final Setting.Key backKey;
   public final Setting.Key frontKey;
   public final Setting.Choice mode;
   private CameraType previous;
   private int heldKey = -1;

   public BehindYou() {
      super("behindyou", "BehindYou", "Keys for the front and back camera views.", Category.QOL, "BehindYouV3", true);
      this.backKey = this.add(new Setting.Key("back_key", "Back View Key", "", -1));
      this.frontKey = this.add(new Setting.Key("front_key", "Front View Key", "", -1));
      this.mode = this.add(new Setting.Choice("mode", "Mode", "", 0, "Hold", "Toggle"));
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (!this.on() || k < 0) return false;
      CameraType target;
      if (k == this.backKey.get()) target = CameraType.THIRD_PERSON_BACK;
      else if (k == this.frontKey.get()) target = CameraType.THIRD_PERSON_FRONT;
      else return false;
      boolean hold = this.mode.get() == 0;
      if (pressed) {
         if (!hold && mc.options.getCameraType() == target && this.previous != null) {
            mc.options.setCameraType(this.previous);
            this.previous = null;
         } else {
            if (this.previous == null) this.previous = mc.options.getCameraType();
            mc.options.setCameraType(target);
            this.heldKey = k;
         }
      } else if (hold && k == this.heldKey && this.previous != null) {
         mc.options.setCameraType(this.previous);
         this.previous = null;
         this.heldKey = -1;
      }
      return true;
   }
}

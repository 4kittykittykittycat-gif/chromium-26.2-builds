package eagler.oneclient.mods;

import eagler.oneclient.Module;

/** ShakeTweaks: no camera shake when you take damage. */
public final class NoHurtCam extends Module {
   public NoHurtCam() {
      super("shaketweaks", "No Hurt Cam", "Stop the camera shaking when you take damage.", Category.PVP, "ShakeTweaks", false);
   }
}

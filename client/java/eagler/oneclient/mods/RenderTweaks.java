package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** RenderTweaks: no fog, no nausea warp. */
public final class RenderTweaks extends Module {
   public final Setting.Bool noFog;
   public final Setting.Bool noNausea;

   public RenderTweaks() {
      super("rendertweaks", "RenderTweaks", "Remove fog and the nausea effect.", Category.VISUAL, "RenderTweaks", false);
      this.noFog = this.add(new Setting.Bool("no_fog", "Remove Distance Fog", "", true));
      this.noNausea = this.add(new Setting.Bool("no_nausea", "Remove Nausea / Portal Warp", "", false));
   }
}

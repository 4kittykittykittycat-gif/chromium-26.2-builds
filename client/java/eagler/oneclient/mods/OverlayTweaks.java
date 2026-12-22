package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** OverlayTweaks: lower the fire overlay, hide the pumpkin and frost overlays. */
public final class OverlayTweaks extends Module {
   public final Setting.Slider fireHeight;
   public final Setting.Bool hidePumpkin;
   public final Setting.Bool hideFreeze;

   public OverlayTweaks() {
      super("overlaytweaks", "OverlayTweaks", "Fire, pumpkin and powder snow overlays.", Category.VISUAL, "OverlayTweaks", false);
      this.fireHeight = this.add(new Setting.Slider("fire_height", "Lower Fire Overlay", "How far the burning overlay moves down.", 0, 0.5, 0.01, 0.25, ""));
      this.hidePumpkin = this.add(new Setting.Bool("pumpkin", "Hide Pumpkin Overlay", "", true));
      this.hideFreeze = this.add(new Setting.Bool("freeze", "Hide Powder Snow Overlay", "", false));
   }
}

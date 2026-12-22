package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** Dropped Item Tweaks: size of items on the ground. */
public final class DroppedItemTweaks extends Module {
   public final Setting.Slider scale;

   public DroppedItemTweaks() {
      super("droppeditemtweaks", "Dropped Item Tweaks", "Change the size of dropped items.", Category.VISUAL, "Dropped Item Tweaks", false);
      this.scale = this.add(new Setting.Slider("scale", "Item Scale", "", 0.25, 3, 0.05, 1, "x"));
   }
}

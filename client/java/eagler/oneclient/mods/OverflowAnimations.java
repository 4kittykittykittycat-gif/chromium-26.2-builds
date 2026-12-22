package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** OverflowAnimations: classic (1.7) animation options. */
public final class OverflowAnimations extends Module {
   public final Setting.Bool noCooldown;
   public final Setting.Bool instantSneak;
   public final Setting.Slider itemX;
   public final Setting.Slider itemY;
   public final Setting.Slider itemZ;
   public final Setting.Slider itemScale;

   public OverflowAnimations() {
      super("overflowanimations", "OverflowAnimations", "Classic animations and held item position.", Category.VISUAL, "OverflowAnimations", false);
      this.noCooldown = this.add(new Setting.Bool("no_cooldown", "No Cooldown Animation", "Your item doesn't dip after attacking, like 1.8.", true));
      this.instantSneak = this.add(new Setting.Bool("instant_sneak", "Instant Sneak", "The camera drops instantly when sneaking, like 1.7.", false));
      this.itemX = this.add(new Setting.Slider("item_x", "Held Item X", "", -1, 1, 0.01, 0, "")).in("Held Item");
      this.itemY = this.add(new Setting.Slider("item_y", "Held Item Y", "", -1, 1, 0.01, 0, "")).in("Held Item");
      this.itemZ = this.add(new Setting.Slider("item_z", "Held Item Z", "", -1, 1, 0.01, 0, "")).in("Held Item");
      this.itemScale = this.add(new Setting.Slider("item_scale", "Held Item Scale", "", 0.1, 2, 0.05, 1, "x")).in("Held Item");
   }
}

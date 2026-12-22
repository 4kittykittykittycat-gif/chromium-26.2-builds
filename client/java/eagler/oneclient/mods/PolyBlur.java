package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** PolyBlur: how strongly menus blur the game behind them. */
public final class PolyBlur extends Module {
   public final Setting.Slider strength;

   public PolyBlur() {
      super("polyblur", "PolyBlur", "Background blur strength in menus.", Category.VISUAL, "PolyBlur", false);
      this.strength = this.add(new Setting.Slider("strength", "Blur Strength", "0 turns the blur off.", 0, 10, 1, 8, ""));
   }
}

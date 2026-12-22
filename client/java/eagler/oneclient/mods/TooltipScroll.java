package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** Tooltip Scroll: scroll long tooltips with the mouse wheel. */
public final class TooltipScroll extends Module {
   public final Setting.Slider speed;
   public int offset;
   public long lastShown;

   public TooltipScroll() {
      super("tooltipscroll", "Tooltip Scroll", "Scroll tooltips that don't fit on screen.", Category.QOL, "Tooltip Scroll", true);
      this.speed = this.add(new Setting.Slider("speed", "Scroll Speed", "", 2, 40, 1, 12, "px"));
   }
}

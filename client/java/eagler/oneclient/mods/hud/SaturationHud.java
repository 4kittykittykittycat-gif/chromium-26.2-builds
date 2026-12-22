package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class SaturationHud extends TextHud {
   public SaturationHud() {
      super("hud_saturation", "Saturation", "Hidden food saturation.", "EvergreenHUD", false, 0.3, 0.385, 250);
   }

   @Override
   protected String title() {
      return "Saturation";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.player == null) return "5.0";
      return Math.round(mc.player.getFoodData().getSaturationLevel() * 10) / 10.0 + "";
   }
}

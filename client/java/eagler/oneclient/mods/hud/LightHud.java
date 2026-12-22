package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class LightHud extends TextHud {
   public LightHud() {
      super("hud_light", "Light Level", "Light level at your feet.", "EvergreenHUD", false, 0.3, 0.16, 250);
   }

   @Override
   protected String title() {
      return "Light";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null && mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.level == null || mc.player == null) return "15";
      return Integer.toString(mc.level.getMaxLocalRawBrightness(mc.player.blockPosition()));
   }
}

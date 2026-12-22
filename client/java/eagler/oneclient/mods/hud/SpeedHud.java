package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class SpeedHud extends TextHud {
   public SpeedHud() {
      super("hud_speed", "Speed", "Horizontal speed in blocks per second.", "EvergreenHUD", false, 0.005, 0.46, 100);
   }

   @Override
   protected String title() {
      return "Speed";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.player == null) return "4.32 m/s";
      double dx = mc.player.getX() - mc.player.xo;
      double dz = mc.player.getZ() - mc.player.zo;
      double bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
      return Math.round(bps * 100.0) / 100.0 + " m/s";
   }
}

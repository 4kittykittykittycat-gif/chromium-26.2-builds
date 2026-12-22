package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class RotationHud extends TextHud {
   public RotationHud() {
      super("hud_rotation", "Yaw / Pitch", "Your exact view angles.", "EvergreenHUD", false, 0.3, 0.085, 100);
   }

   @Override
   protected String title() {
      return "Yaw/Pitch";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.player == null) return "0.0 / 0.0";
      float yaw = mc.player.getYRot() % 360;
      if (yaw > 180) yaw -= 360;
      if (yaw < -180) yaw += 360;
      return Math.round(yaw * 10) / 10.0 + " / " + Math.round(mc.player.getXRot() * 10) / 10.0;
   }
}

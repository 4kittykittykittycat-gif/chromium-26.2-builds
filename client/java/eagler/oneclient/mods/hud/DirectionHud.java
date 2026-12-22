package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class DirectionHud extends TextHud {
   private static final String[] NAMES = {"South (+Z)", "South West", "West (-X)", "North West", "North (-Z)", "North East", "East (+X)", "South East"};

   public DirectionHud() {
      super("hud_direction", "Direction", "The way you are facing.", "EvergreenHUD", false, 0.005, 0.235, 100);
   }

   @Override
   protected String title() {
      return "Facing";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.player == null) return NAMES[4];
      float yaw = mc.player.getYRot() % 360.0F;
      if (yaw < 0) yaw += 360.0F;
      int i = (int)Math.floor((yaw + 22.5F) / 45.0F) & 7;
      return NAMES[i];
   }
}

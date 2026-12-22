package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class FpsHud extends TextHud {
   public FpsHud() {
      super("hud_fps", "FPS", "Frames per second.", "EvergreenHUD", true, 0.005, 0.01, 250);
   }

   @Override
   protected String title() {
      return "FPS";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      return Integer.toString(mc.getFps());
   }
}

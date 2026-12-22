package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class GameTimeHud extends TextHud {
   public GameTimeHud() {
      super("hud_gametime", "In-Game Time", "Time of day in the world.", "EvergreenHUD", false, 0.3, 0.235, 500);
   }

   @Override
   protected String title() {
      return "World Time";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      long t = mc.level == null ? 6000 : mc.level.getOverworldClockTime();
      long ticks = ((t % 24000) + 24000 + 6000) % 24000;
      int h = (int)(ticks / 1000);
      int m = (int)(ticks % 1000 * 60 / 1000);
      return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
   }
}

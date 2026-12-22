package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class PlayTimeHud extends TextHud {
   private final long start = System.currentTimeMillis();

   public PlayTimeHud() {
      super("hud_playtime", "Play Time", "How long this session has run.", "EvergreenHUD", false, 0.3, 0.31, 1000);
   }

   @Override
   protected String title() {
      return "Session";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      long s = (System.currentTimeMillis() - this.start) / 1000;
      long h = s / 3600, m = s / 60 % 60, sec = s % 60;
      return (h > 0 ? h + ":" + (m < 10 ? "0" : "") : "") + m + ":" + (sec < 10 ? "0" : "") + sec;
   }
}

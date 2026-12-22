package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class DayHud extends TextHud {
   public DayHud() {
      super("hud_day", "Day Counter", "In-game day number.", "EvergreenHUD", false, 0.005, 0.61, 1000);
   }

   @Override
   protected String title() {
      return "Day";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.level == null) return "1";
      return Long.toString(mc.level.getOverworldClockTime() / 24000L + 1L);
   }
}

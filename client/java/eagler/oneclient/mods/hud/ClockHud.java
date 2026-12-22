package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.TextHud;
import java.util.Calendar;
import net.minecraft.client.Minecraft;

public final class ClockHud extends TextHud {
   public final Setting.Choice format;

   public ClockHud() {
      super("hud_clock", "Clock", "Your local time.", "EvergreenHUD", false, 0.005, 0.385, 1000);
      this.format = this.add(new Setting.Choice("format", "Format", "", 0, "24 Hour", "12 Hour"));
   }

   @Override
   protected String title() {
      return "Time";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      Calendar c = Calendar.getInstance();
      int h = c.get(Calendar.HOUR_OF_DAY);
      int m = c.get(Calendar.MINUTE);
      String suffix = "";
      if (this.format.get() == 1) {
         suffix = h < 12 ? " AM" : " PM";
         h %= 12;
         if (h == 0) h = 12;
      }
      return (h < 10 && this.format.get() == 0 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m + suffix;
   }
}

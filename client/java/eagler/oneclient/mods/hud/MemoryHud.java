package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class MemoryHud extends TextHud {
   public MemoryHud() {
      super("hud_memory", "Memory", "Memory used by the game.", "EvergreenHUD", false, 0.3, 0.61, 1000);
   }

   @Override
   protected String title() {
      return "Memory";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      try {
         Runtime r = Runtime.getRuntime();
         long used = (r.totalMemory() - r.freeMemory()) / 1048576L;
         long max = r.maxMemory() / 1048576L;
         return max > 0 && max < Long.MAX_VALUE / 1048576L ? used + " / " + max + " MB" : used + " MB";
      } catch (Throwable t) {
         return "N/A";
      }
   }
}

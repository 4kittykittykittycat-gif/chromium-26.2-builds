package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class BiomeHud extends TextHud {
   public BiomeHud() {
      super("hud_biome", "Biome", "The biome you are in.", "EvergreenHUD", false, 0.005, 0.685, 500);
   }

   @Override
   protected String title() {
      return "Biome";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null && mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.level == null || mc.player == null) return "Plains";
      String path = mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("unknown");
      StringBuilder sb = new StringBuilder(path.length());
      boolean up = true;
      for (int i = 0; i < path.length(); i++) {
         char c = path.charAt(i);
         if (c == '_') {
            sb.append(' ');
            up = true;
         } else {
            sb.append(up ? Character.toUpperCase(c) : c);
            up = false;
         }
      }
      return sb.toString();
   }
}

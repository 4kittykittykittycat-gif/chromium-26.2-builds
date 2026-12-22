package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class BlockAboveHud extends TextHud {
   public BlockAboveHud() {
      super("hud_blockabove", "Block Above", "Blocks of headroom above you.", "EvergreenHUD", false, 0.3, 0.535, 250);
   }

   @Override
   protected String title() {
      return "Above";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null && mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.level == null || mc.player == null) return "3";
      BlockPos p = mc.player.blockPosition().above(2);
      for (int i = 0; i < 12; i++) {
         if (!mc.level.getBlockState(p.above(i)).isAir()) return Integer.toString(i);
      }
      return "None";
   }
}

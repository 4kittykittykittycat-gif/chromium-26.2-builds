package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class EntitiesHud extends TextHud {
   public EntitiesHud() {
      super("hud_entities", "Entities", "Entities loaded around you.", "EvergreenHUD", false, 0.3, 0.46, 500);
   }

   @Override
   protected String title() {
      return "Entities";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.level != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      return mc.level == null ? "42" : Integer.toString(mc.level.getEntityCount());
   }
}

package eagler.oneclient.mods.hud;

import eagler.oneclient.OneClient;
import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

/** PolySprint's status text. */
public final class SprintHud extends TextHud {
   public SprintHud() {
      super("hud_sprint", "Sprint Status", "Shows when toggle sprint or sneak is on.", "PolySprint", true, 0.005, 0.985, 100);
      this.showTitle.defaultTo(false);
      this.background.defaultTo(false);
   }

   @Override
   protected String title() {
      return "";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return OneClient.sprint != null && OneClient.sprint.on() && OneClient.sprint.status(mc) != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      String s = OneClient.sprint == null ? null : OneClient.sprint.status(mc);
      return s == null ? "Sprinting (Toggled)" : s;
   }
}

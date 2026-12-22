package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

/** Consecutive hits without taking damage. */
public final class ComboHud extends TextHud {
   private int combo;
   private long last;
   private int lastHurt;

   public ComboHud() {
      super("hud_combo", "Combo", "Hits in a row without getting hit.", "EvergreenHUD", false, 0.005, 0.76, 100);
   }

   public void hit() {
      this.combo++;
      this.last = System.currentTimeMillis();
   }

   @Override
   public void tick(final Minecraft mc) {
      if (mc.player == null) return;
      int hurt = mc.player.hurtTime;
      if (hurt > this.lastHurt || System.currentTimeMillis() - this.last > 3000) this.combo = 0;
      this.lastHurt = hurt;
   }

   @Override
   protected String title() {
      return "Combo";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      return Integer.toString(this.combo);
   }
}

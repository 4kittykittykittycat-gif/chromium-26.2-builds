package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class CpsHud extends TextHud {
   private static final int MAX = 64;
   private final long[][] clicks = new long[2][MAX];
   private final int[] head = new int[2];
   public final Setting.Choice buttons;

   public CpsHud() {
      super("hud_cps", "CPS", "Clicks per second.", "EvergreenHUD", true, 0.005, 0.085, 100);
      this.buttons = this.add(new Setting.Choice("buttons", "Buttons", "", 0, "Left | Right", "Left", "Right"));
   }

   public void click(final int button) {
      if (button < 0 || button > 1) return;
      this.clicks[button][this.head[button]] = System.currentTimeMillis();
      this.head[button] = (this.head[button] + 1) % MAX;
   }

   public int cps(final int button) {
      long cutoff = System.currentTimeMillis() - 1000L;
      int n = 0;
      for (long t : this.clicks[button]) if (t > cutoff) n++;
      return n;
   }

   @Override
   protected String title() {
      return "CPS";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      switch (this.buttons.get()) {
         case 1:
            return Integer.toString(this.cps(0));
         case 2:
            return Integer.toString(this.cps(1));
         default:
            return this.cps(0) + " | " + this.cps(1);
      }
   }
}

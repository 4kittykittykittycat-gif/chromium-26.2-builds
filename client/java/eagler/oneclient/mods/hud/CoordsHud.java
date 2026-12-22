package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;

public final class CoordsHud extends TextHud {
   public final Setting.Choice decimals;

   public CoordsHud() {
      super("hud_coords", "Coordinates", "Your position.", "EvergreenHUD", true, 0.005, 0.16, 100);
      this.decimals = this.add(new Setting.Choice("decimals", "Decimals", "", 0, "0", "1", "2"));
   }

   @Override
   protected String title() {
      return "XYZ";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   private String fmt(final double v) {
      int d = this.decimals.get();
      if (d == 0) return Integer.toString((int)Math.floor(v));
      double p = d == 1 ? 10.0 : 100.0;
      double r = Math.floor(v * p) / p;
      String s = Double.toString(r);
      int dot = s.indexOf('.');
      if (dot >= 0 && s.length() - dot - 1 < d) s = s + "0";
      return s;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (mc.player == null) return "0, 64, 0";
      return this.fmt(mc.player.getX()) + ", " + this.fmt(mc.player.getY()) + ", " + this.fmt(mc.player.getZ());
   }
}

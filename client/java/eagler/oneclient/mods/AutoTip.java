package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Hypixel AutoTip: runs /tip all every few minutes while on Hypixel. */
public final class AutoTip extends Module {
   public final Setting.Slider minutes;
   private long last;

   public AutoTip() {
      super("hypixelautotip", "Hypixel AutoTip", "Tip boosters automatically on Hypixel.", Category.UTILITY, "Hypixel AutoTip", false);
      this.minutes = this.add(new Setting.Slider("interval", "Interval", "", 5, 60, 1, 15, " min"));
   }

   @Override
   public void tick(final Minecraft mc) {
      if (!this.on() || mc.player == null || mc.getConnection() == null) {
         this.last = 0;
         return;
      }
      ServerData sd = mc.getCurrentServer();
      if (sd == null || sd.ip == null || !sd.ip.toLowerCase().contains("hypixel")) return;
      long now = System.currentTimeMillis();
      if (this.last == 0) this.last = now - (long)(this.minutes.get() * 60000) + 30000;
      if (now - this.last >= (long)(this.minutes.get() * 60000)) {
         this.last = now;
         mc.getConnection().sendCommand("tip all");
      }
   }
}

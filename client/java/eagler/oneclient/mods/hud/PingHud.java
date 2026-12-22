package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingHud extends TextHud {
   public PingHud() {
      super("hud_ping", "Ping", "Latency to the server.", "EvergreenHUD", false, 0.005, 0.31, 1000);
   }

   @Override
   protected String title() {
      return "Ping";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null && !mc.hasSingleplayerServer();
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      ClientPacketListener conn = mc.getConnection();
      if (conn == null || mc.player == null) return "42 ms";
      PlayerInfo info = conn.getPlayerInfo(mc.player.getUUID());
      return info == null ? "? ms" : info.getLatency() + " ms";
   }
}

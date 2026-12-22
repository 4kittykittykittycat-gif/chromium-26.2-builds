package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class ServerHud extends TextHud {
   public ServerHud() {
      super("hud_server", "Server Address", "The server you are on.", "EvergreenHUD", false, 0.005, 0.535, 1000);
   }

   @Override
   protected String title() {
      return "Server";
   }

   @Override
   protected boolean visible(final Minecraft mc) {
      return mc.player != null;
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      ServerData data = mc.getCurrentServer();
      if (data != null && data.ip != null) return data.ip;
      return mc.hasSingleplayerServer() ? "Singleplayer" : "play.example.net";
   }
}

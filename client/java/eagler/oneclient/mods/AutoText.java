package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** AutoText: keys that send a chat message or command. */
public final class AutoText extends Module {
   private static final int SLOTS = 4;
   private final Setting.Key[] keys = new Setting.Key[SLOTS];
   private final Setting.Text[] texts = new Setting.Text[SLOTS];
   private long lastSent;

   public AutoText() {
      super("autotext", "AutoText", "Send a message or command with one key.", Category.UTILITY, "AutoText", false);
      String[] defaults = {"gg", "/hub", "", ""};
      for (int i = 0; i < SLOTS; i++) {
         this.keys[i] = this.add(new Setting.Key("key" + (i + 1), "Key " + (i + 1), "", -1));
         this.texts[i] = this.add(new Setting.Text("text" + (i + 1), "Message " + (i + 1), "Start with / for a command.", defaults[i], 256));
      }
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (!this.on() || k < 0) return false;
      for (int i = 0; i < SLOTS; i++) {
         if (this.keys[i].get() == k) {
            if (pressed) this.send(mc, this.texts[i].get());
            return true;
         }
      }
      return false;
   }

   private void send(final Minecraft mc, final String raw) {
      String msg = raw == null ? "" : raw.trim();
      ClientPacketListener conn = mc.getConnection();
      if (msg.isEmpty() || conn == null || mc.player == null) return;
      long now = System.currentTimeMillis();
      if (now - this.lastSent < 750) return;
      this.lastSent = now;
      if (msg.startsWith("/")) conn.sendCommand(msg.substring(1));
      else conn.sendChat(msg);
   }
}

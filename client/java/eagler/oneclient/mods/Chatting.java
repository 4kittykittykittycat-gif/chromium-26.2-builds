package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.Calendar;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Chatting: timestamps on chat messages. */
public final class Chatting extends Module {
   public final Setting.Bool timestamps;
   public final Setting.Choice format;
   public final Setting.Bool seconds;
   public final Setting.Bool heads;
   public final Setting.Bool compact;

   public Chatting() {
      super("chatting", "Chatting", "Chat timestamps.", Category.QOL, "Chatting", true);
      this.timestamps = this.add(new Setting.Bool("timestamps", "Timestamps", "Show the time each message arrived.", true));
      this.format = this.add(new Setting.Choice("format", "Time Format", "", 0, "24 Hour", "12 Hour"));
      this.seconds = this.add(new Setting.Bool("seconds", "Show Seconds", "", false));
      this.heads = this.add(new Setting.Bool("heads", "Chat Heads", "Show the sender's head next to player messages.", true));
      this.compact = this.add(new Setting.Bool("compact", "Compact Duplicates", "Repeated messages become one line with a counter.", true));
   }

   /** The sender's head for messages like "<Name> hi" or "[Rank] Name: hi", if they're in the tab list. */
   private Component head(final Component message) {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      net.minecraft.client.multiplayer.ClientPacketListener conn = mc.getConnection();
      if (conn == null) return null;
      String s = message.getString();
      String name = null;
      if (s.startsWith("<")) {
         int e = s.indexOf('>');
         if (e > 1) name = s.substring(1, e);
      } else {
         int colon = s.indexOf(':');
         if (colon > 0 && colon < 48) {
            String before = s.substring(0, colon).trim();
            int sp = before.lastIndexOf(' ');
            name = sp >= 0 ? before.substring(sp + 1) : before;
         }
      }
      if (name == null || name.length() < 2 || name.length() > 16) return null;
      net.minecraft.client.multiplayer.PlayerInfo info = conn.getPlayerInfo(name);
      if (info == null) return null;
      return Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(
         net.minecraft.world.item.component.ResolvableProfile.createResolved(info.getProfile()), true));
   }

   public Component decorate(final Component message) {
      Component out = message;
      if (this.heads.get()) {
         Component h = this.head(message);
         if (h != null) out = Component.empty().append(h).append(" ").append(message);
      }
      return this.stamp(out);
   }

   private Component stamp(final Component message) {
      if (!this.timestamps.get()) return message;
      Calendar c = Calendar.getInstance();
      int h = c.get(Calendar.HOUR_OF_DAY);
      String suffix = "";
      if (this.format.get() == 1) {
         suffix = h < 12 ? " AM" : " PM";
         h = h % 12;
         if (h == 0) h = 12;
      }
      StringBuilder sb = new StringBuilder(16).append('[');
      sb.append(h < 10 && this.format.get() == 0 ? "0" : "").append(h).append(':');
      int m = c.get(Calendar.MINUTE);
      sb.append(m < 10 ? "0" : "").append(m);
      if (this.seconds.get()) {
         int s = c.get(Calendar.SECOND);
         sb.append(':').append(s < 10 ? "0" : "").append(s);
      }
      sb.append(suffix).append("] ");
      return Component.literal(sb.toString()).withStyle(ChatFormatting.GRAY).append(message);
   }
}

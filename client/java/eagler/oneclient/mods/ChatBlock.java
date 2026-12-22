package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.Locale;

/** ChatBlock: hide chat messages that contain words from your block list. */
public final class ChatBlock extends Module {
   public final Setting.Text words;
   private String cachedRaw;
   private String[] cached = new String[0];

   public ChatBlock() {
      super("chatblock", "ChatBlock", "Hide messages containing blocked words.", Category.QOL, "ChatBlock", false);
      this.words = this.add(new Setting.Text("words", "Blocked Words", "Comma separated, e.g. buy,discord.gg", "", 512));
   }

   public boolean blocked(final String message) {
      String raw = this.words.get();
      if (!raw.equals(this.cachedRaw)) {
         this.cachedRaw = raw;
         String[] parts = raw.split(",");
         int n = 0;
         for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim().toLowerCase(Locale.ROOT);
            if (!parts[i].isEmpty()) parts[n++] = parts[i];
         }
         this.cached = java.util.Arrays.copyOf(parts, n);
      }
      if (this.cached.length == 0) return false;
      String m = message.toLowerCase(Locale.ROOT);
      for (String w : this.cached) if (m.contains(w)) return true;
      return false;
   }
}

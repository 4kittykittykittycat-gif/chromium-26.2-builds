package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Simple Nick Hider: replaces your username in chat and on your name tag. */
public final class NickHider extends Module {
   public final Setting.Text nick;

   public NickHider() {
      super("simplenickhider", "Nick Hider", "Replace your username with a nickname on your screen.", Category.UTILITY, "Simple Nick Hider", false);
      this.nick = this.add(new Setting.Text("nick", "Nickname", "", "You", 32));
   }

   public String name() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getUser() == null ? null : mc.getUser().getName();
   }

   public String replace(final String s) {
      String n = this.name();
      return n == null || n.isEmpty() || s == null ? s : s.replace(n, this.nick.get());
   }

   public Component replace(final Component c) {
      String n = this.name();
      if (n == null || n.isEmpty() || !c.getString().contains(n)) return c;
      MutableComponent out = Component.empty();
      c.visit((style, text) -> {
         out.append(Component.literal(text.replace(n, this.nick.get())).withStyle(style));
         return Optional.empty();
      }, Style.EMPTY);
      return out;
   }
}

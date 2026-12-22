package eagler.oneclient.gui;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Small centred dialog asking for a line of text (profile names). */
public final class TextPrompt implements Popup {
   private final String title;
   private final Consumer<String> onDone;
   private final float cx;
   private final float cy;
   private String value;

   public TextPrompt(final String title, final String initial, final float cx, final float cy, final Consumer<String> onDone) {
      this.title = title;
      this.value = initial == null ? "" : initial;
      this.cx = cx;
      this.cy = cy;
      this.onDone = onDone;
   }

   private float x() { return this.cx - 90; }
   private float y() { return this.cy - 32; }

   @Override
   public void render(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      g.nextStratum();
      float x = this.x(), y = this.y();
      Ui.round(g, x + 1, y + 2, 180, 64, 7, 0x50000000);
      Ui.round(g, x, y, 180, 64, 7, t.popup);
      Ui.border(g, x, y, 180, 64, 7, t.border);
      Ui.text(g, this.title, x + 10, y + 8, 8, Ui.SEMIBOLD, t.text);
      Controls.pill(g, "prompt", x + 10, y + 22, 160, 15, this.value + (System.currentTimeMillis() / 500 % 2 == 0 ? "|" : ""), -1, false, true);
      boolean okH = Ui.in(mx, my, x + 118, y + 44, 52, 13);
      Ui.round(g, x + 118, y + 44, 52, 13, 4, okH ? Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.15F) : Theme.accent());
      Ui.textCenter(g, "Save", x + 144, y + 50.5F, 7, Ui.SEMIBOLD, t.accentText);
      boolean cH = Ui.in(mx, my, x + 62, y + 44, 52, 13);
      Ui.round(g, x + 62, y + 44, 52, 13, 4, cH ? Theme.mix(t.component, 0xFFFFFFFF, 0.08F) : t.component);
      Ui.textCenter(g, "Cancel", x + 88, y + 50.5F, 7, Ui.SEMIBOLD, t.text);
   }

   @Override
   public boolean click(final double mx, final double my, final int button) {
      float x = this.x(), y = this.y();
      if (Ui.in(mx, my, x + 118, y + 44, 52, 13)) {
         Ui.click();
         this.onDone.accept(this.value.trim());
         return false;
      }
      if (Ui.in(mx, my, x + 62, y + 44, 52, 13)) {
         Ui.click();
         return false;
      }
      return Ui.in(mx, my, x, y, 180, 64);
   }

   @Override
   public boolean key(final KeyEvent event) {
      if (event.key() == 259 && !this.value.isEmpty()) this.value = this.value.substring(0, this.value.length() - 1);
      else if (event.isConfirmation()) this.onDone.accept(this.value.trim());
      return true;
   }

   @Override
   public boolean chr(final CharacterEvent event) {
      if (event.isAllowedChatCharacter() && this.value.length() < 24) this.value += event.codepointAsString();
      return true;
   }

   public boolean submitted(final KeyEvent event) {
      return event.isConfirmation();
   }
}

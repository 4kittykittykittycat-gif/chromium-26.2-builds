package eagler.oneclient.gui;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/** OneConfig dropdown: the option list opened under a dropdown pill. */
public final class DropdownPopup implements Popup {
   private static final float ROW = 14;
   private final float x;
   private final float y;
   private final float w;
   private final String[] options;
   private final int selected;
   private final IntConsumer onPick;
   private final long opened = System.nanoTime();
   private float scroll;

   public DropdownPopup(final float x, final float y, final float w, final String[] options, final int selected, final IntConsumer onPick, final int screenH) {
      this.w = w;
      this.options = options;
      this.selected = selected;
      this.onPick = onPick;
      float h = this.height();
      this.x = x;
      this.y = y + h > screenH - 4 ? Math.max(4, y - h - 22) : y;
   }

   private float height() {
      return Math.min(this.options.length, 9) * ROW + 4;
   }

   @Override
   public void render(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      float open = Anim.easeOut((System.nanoTime() - this.opened) / 1.2E8F);
      float h = this.height() * (Anim.enabled() ? open : 1);
      g.nextStratum();
      Ui.round(g, this.x + 1, this.y + 2, this.w, h, 5, 0x40000000);
      Ui.round(g, this.x, this.y, this.w, h, 5, t.popup);
      Ui.border(g, this.x, this.y, this.w, h, 5, t.border);
      Ui.scissor(g, this.x, this.y, this.w, h);
      float ry = this.y + 2 - this.scroll;
      for (int i = 0; i < this.options.length; i++) {
         boolean hov = Ui.in(mx, my, this.x + 2, ry, this.w - 4, ROW) && my >= this.y && my < this.y + h;
         if (i == this.selected) Ui.round(g, this.x + 2, ry, this.w - 4, ROW, 3, Theme.withAlpha(Theme.accent(), 0.18F));
         else if (hov) Ui.round(g, this.x + 2, ry, this.w - 4, ROW, 3, Theme.hover(1));
         Ui.textMid(g, Ui.ellipsize(this.options[i], this.w - 22, 7, Ui.REGULAR), this.x + 7, ry + ROW / 2, 7, Ui.REGULAR, i == this.selected ? Theme.accent() : t.text);
         if (i == this.selected) Ui.icon(g, UiAssets.ICON_CHECK, this.x + this.w - 13, ry + 3.5F, 7, Theme.accent());
         ry += ROW;
      }
      g.disableScissor();
   }

   @Override
   public boolean click(final double mx, final double my, final int button) {
      if (!Ui.in(mx, my, this.x, this.y, this.w, this.height())) return false;
      int i = (int)((my - this.y - 2 + this.scroll) / ROW);
      if (i >= 0 && i < this.options.length) {
         Ui.click();
         this.onPick.accept(i);
      }
      return false;
   }

   public boolean scrolled(final double amount) {
      float max = Math.max(0, this.options.length * ROW + 4 - this.height());
      this.scroll = (float)Math.max(0, Math.min(max, this.scroll - amount * ROW));
      return true;
   }

   @Override
   public boolean key(final KeyEvent event) {
      return false;
   }
}

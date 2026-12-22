package eagler.oneclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Clickable text drawn in the OneClient font (main menu footer). */
public final class TextLink extends AbstractButton {
   private final Runnable action;
   private final float size;
   private final int color;

   public TextLink(final int x, final int y, final int w, final int h, final Component text, final float size, final int color, final Runnable action) {
      super(x, y, w, h, text);
      this.action = action;
      this.size = size;
      this.color = color;
   }

   @Override
   public void onPress(final InputWithModifiers input) {
      this.action.run();
   }

   @Override
   protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
      int c = this.isHoveredOrFocused() ? 0xFFFFFFFF : this.color;
      Ui.text(g, this.getMessage().getString(), this.getX() + 1, this.getY() + 1, this.size, Ui.REGULAR, 0x33000000);
      Ui.text(g, this.getMessage().getString(), this.getX(), this.getY(), this.size, Ui.REGULAR, c);
   }

   @Override
   protected void updateWidgetNarration(final NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}

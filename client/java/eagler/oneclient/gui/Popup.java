package eagler.oneclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** A floating panel (dropdown list, colour picker, text prompt) shown above an OneClient screen. */
public interface Popup {
   void render(GuiGraphicsExtractor g, int mx, int my);

   /** Return false to close the popup (click outside). */
   boolean click(double mx, double my, int button);

   default void drag(final double mx, final double my) {
   }

   default void release() {
   }

   default boolean key(final KeyEvent event) {
      return false;
   }

   default boolean chr(final CharacterEvent event) {
      return false;
   }
}

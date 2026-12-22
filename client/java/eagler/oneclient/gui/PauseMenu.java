package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/** The OneClient button added under the pause menu. */
public final class PauseMenu {
   private PauseMenu() {
   }

   public static boolean enabled() {
      OneClient.init();
      return OneClient.core == null || OneClient.core.pauseButton.get();
   }

   public static AbstractWidget button(final PauseScreen screen, final Button below) {
      int w = 204;
      int x = screen.width / 2 - w / 2;
      int y = below != null ? below.getY() + below.getHeight() + 8 : screen.height - 40;
      return new GlassButton(x, y, w, 20, Component.literal("OneClient Mods"), UiAssets.ICON_ONECLIENT, false, false, GlassButton.SECONDARY,
         () -> Minecraft.getInstance().gui.setScreen(new ModsScreen(screen))).radius(4).fontSize(7.5F);
   }
}

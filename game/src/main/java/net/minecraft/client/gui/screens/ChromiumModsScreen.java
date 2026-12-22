package net.minecraft.client.gui.screens;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Chromium Client's own mods menu, opened from the title screen.
 * Mods built into Chromium Client are listed here.
 */
public class ChromiumModsScreen extends Screen {
   private static final Component TITLE = Component.literal("Chromium Mods");
   private final Screen lastScreen;
   private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

   public ChromiumModsScreen(final Screen lastScreen) {
      super(TITLE);
      this.lastScreen = lastScreen;
   }

   private static Component bodyText() {
      return Component.literal("Chromium Client")
         .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
         .append(Component.literal("\nby maz_35").withStyle(ChatFormatting.GRAY))
         .append(Component.literal("\n\nNo Chromium mods installed yet.").withStyle(ChatFormatting.WHITE))
         .append(Component.literal("\nMods built into Chromium Client will show up here.").withStyle(ChatFormatting.GRAY));
   }

   @Override
   protected void init() {
      this.layout.addTitleHeader(TITLE, this.font);
      int contentWidth = Math.max(260, Math.min(360, this.width - 24));
      int textHeight = Math.max(50, this.layout.getContentHeight() - 58);
      LinearLayout content = this.layout.addToContents(LinearLayout.vertical().spacing(8));
      content.defaultCellSetting().alignHorizontallyCenter();
      content.addChild(new FittingMultiLineTextWidget(0, 0, contentWidth, textHeight, bodyText(), this.font));

      int buttonWidth = (contentWidth - 8) / 2;
      LinearLayout links = content.addChild(LinearLayout.horizontal().spacing(8));
      links.addChild(Button.builder(Component.literal("Credits"), button -> this.minecraft.gui.setScreen(new EaglerCreditsScreen(this))).width(buttonWidth).build());
      links.addChild(Button.builder(Component.literal("Minecraft Credits"),
            button -> this.minecraft.gui.setScreen(new WinScreen(false, () -> this.minecraft.gui.setScreen(this)))).width(buttonWidth).build());

      this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).width(200).build());
      this.layout.visitWidgets(this::addRenderableWidget);
      this.repositionElements();
   }

   @Override
   protected void repositionElements() {
      this.layout.arrangeElements();
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(this.lastScreen);
   }
}

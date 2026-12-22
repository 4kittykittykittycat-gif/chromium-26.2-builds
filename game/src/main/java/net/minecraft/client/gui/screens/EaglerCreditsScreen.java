package net.minecraft.client.gui.screens;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonLinks;

/**
 * Eaglercraft-specific credits, modeled after the CREDITS.txt presentation in
 * the official EaglercraftX 1.8 client while remaining inside the game window.
 */
public class EaglerCreditsScreen extends Screen {
   private static final Component TITLE = Component.translatableWithFallback("eagler.credits.title", "Eaglercraft Credits");
   private final Screen lastScreen;
   private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

   public EaglerCreditsScreen(final Screen lastScreen) {
      super(TITLE);
      this.lastScreen = lastScreen;
   }

   private static Component creditsText() {
      return Component.literal("\u2605 Eaglercraft " + net.lax1dude.eaglercraft.v1_8.EaglercraftVersion.projectForkVersion + " \u2605")
         .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
         .append(Component.literal("\nMinecraft 26.4 for the browser").withStyle(ChatFormatting.WHITE))
         .append(Component.literal("\n\n\u2605 maz_35 \u2605").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
         .append(Component.literal("\nLead developer of the 26.4 port. Ported Minecraft Java 26.4 to Eaglercraft: the new WebGL 2 renderer"
            + " for the 26.4 graphics engine, the browser shader pipeline, window and input emulation, the integrated singleplayer"
            + " server, world loading and saving, the build and release pipeline, and every fix along the way.").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal("\n\n\u2605 Eaglercraft Online \u2605").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
         .append(Component.literal("\nCo-creators of the 26.4 port. Development, testing, releases and everything we built together to bring"
            + " Eaglercraft 26.4 to life.").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal("\n\nBuilt on the work of").withStyle(ChatFormatting.GRAY))
         .append(Component.literal("\n\nlax1dude").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
         .append(Component.literal("\nCreator of Eaglercraft and EaglercraftX 1.8: TeaVM port, browser platform, multiplayer backends and relays."))
         .append(Component.literal("\n\nayunami2000").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
         .append(Component.literal("\nWebRTC shared worlds, voice chat, touch support and resource packs."))
         .append(Component.literal("\n\ncire3").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
         .append(Component.literal("\nGradle plugin and Kotlin DSL work."))
         .append(Component.literal("\n\no_xer").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
         .append(Component.literal("\nThe earlier 26.2 port this build grew from."))
         .append(Component.literal("\n\nMinecraft and its resources are copyright Mojang Studios. Not an official Minecraft product.")
            .withStyle(ChatFormatting.GRAY));
   }

   @Override
   protected void init() {
      this.layout.addTitleHeader(TITLE, this.font);
      int contentWidth = Math.max(260, Math.min(360, this.width - 24));
      int textHeight = Math.max(50, this.layout.getContentHeight() - 58);
      LinearLayout content = this.layout.addToContents(LinearLayout.vertical().spacing(8));
      content.defaultCellSetting().alignHorizontallyCenter();
      content.addChild(new FittingMultiLineTextWidget(0, 0, contentWidth, textHeight, creditsText(), this.font));

      int buttonWidth = (contentWidth - 16) / 3;
      LinearLayout links = content.addChild(LinearLayout.horizontal().spacing(8));
      links.addChild(Button.builder(Component.translatableWithFallback("eagler.credits.minecraft", "Minecraft Credits"), button -> this.openMinecraftCredits()).width(buttonWidth).build());
      links.addChild(Button.builder(Component.translatableWithFallback("eagler.credits.attribution", "Attribution"), ConfirmLinkScreen.confirmLink(this, CommonLinks.ATTRIBUTION)).width(buttonWidth).build());
      links.addChild(Button.builder(Component.translatableWithFallback("eagler.credits.licenses", "Licenses"), ConfirmLinkScreen.confirmLink(this, CommonLinks.LICENSES)).width(buttonWidth).build());

      this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).width(200).build());
      this.layout.visitWidgets(this::addRenderableWidget);
      this.repositionElements();
   }

   @Override
   protected void repositionElements() {
      this.layout.arrangeElements();
   }

   private void openMinecraftCredits() {
      this.minecraft.gui.setScreen(new WinScreen(false, () -> this.minecraft.gui.setScreen(this)));
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(this.lastScreen);
   }
}

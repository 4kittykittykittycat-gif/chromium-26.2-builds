package net.minecraft.client.gui.screens;

import com.mojang.authlib.minecraft.BanDetails;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Panorama;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.quickplay.QuickPlay;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class TitleScreen extends Screen {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Component TITLE = Component.translatable("narrator.screen.title");
   private static final Component COPYRIGHT_TEXT = Component.translatable("title.credits");
   private static final String DEMO_LEVEL_ID = "Demo_World";
   private @Nullable SplashRenderer splash;
   private boolean fading;
   private long fadeInStart;
   private final LogoRenderer logoRenderer;

   public TitleScreen() {
      this(false);
   }

   public TitleScreen(final boolean fading) {
      this(fading, null);
   }

   public TitleScreen(final boolean fading, final @Nullable LogoRenderer logoRenderer) {
      super(TITLE);
      this.fading = fading;
      this.logoRenderer = Objects.requireNonNullElseGet(logoRenderer, () -> new LogoRenderer(false));
      this.minecraft.gameRenderer.panorama().startSpin();
   }

   public static void registerTextures(final TextureManager textureManager) {
      textureManager.registerForNextReload(LogoRenderer.MINECRAFT_LOGO);
      textureManager.registerForNextReload(LogoRenderer.MINECRAFT_EDITION);
      textureManager.registerForNextReload(Panorama.PANORAMA_OVERLAY);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   protected void init() {
      if (this.splash == null) {
         this.splash = this.minecraft.gui.splashManager().getSplash();
      }

      int copyrightWidth = this.font.width(COPYRIGHT_TEXT);
      int copyrightX = this.width - copyrightWidth - 2;
      int spacing = 24;
      int topPos = this.height / 4 + 48;
      if (this.minecraft.isDemo()) {
         topPos = this.createDemoMenuOptions(topPos, 24);
      } else {
         topPos = this.createNormalMenuOptions(topPos, 24);
      }

      // the same menu as every Eaglercraft Online version: Options... and Edit Profile, language and accessibility beside them
      int eoRow = this.height / 4 + 48 + 72 + 12;
      SpriteIconButton language = this.addRenderableWidget(CommonButtons.language(
         20, b -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true));
      language.setPosition(this.width / 2 - 124, eoRow);
      this.addRenderableWidget(Button.builder(Component.translatable("menu.options"), b -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, false)))
         .bounds(this.width / 2 - 100, eoRow, 98, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Edit Profile"), b -> this.minecraft.gui.setScreen(new net.lax1dude.eaglercraft.v1_8.profile.EaglerProfileScreen26(this)))
         .bounds(this.width / 2 + 2, eoRow, 98, 20).build());
      SpriteIconButton accessibility = this.addRenderableWidget(CommonButtons.accessibility(20, b -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true));
      accessibility.setPosition(this.width / 2 + 104, eoRow);
      this.addRenderableWidget(
         new PlainTextButton(
            copyrightX,
            this.height - 10,
            copyrightWidth,
            10,
            COPYRIGHT_TEXT,
            var1x -> this.minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)),
            this.font
         )
      );
      this.eoOwn = new java.util.ArrayList<>(this.children());
      // Keep the title screen cold. A stopped integrated-server worker owns a
      // private Wasm-GC heap, and starting fresh mesh workers here immediately
      // after Save and Quit defeats deterministic world teardown. The selected
      // play mode starts only the workers it actually needs below.
      // Eagler headless autotest: __eaglerAutoTest='sp' (set by a CDP probe before boot)
      // auto-creates a world to validate the integrated-server path without UI input.
      // Use a NORMAL world (openFresh), not the FLAT testWorld — a flat world skips
      // structure/feature generation and so does NOT exercise the gen steps that a real
      // player's normal world hits (e.g. the gap #14 chunk-gen crash).
      String startupServer = this.minecraft.gui.screen() == this ? pendingStartupServer() : null;
      if (startupServer != null) {
         this.minecraft.execute(() -> {
            if (this.minecraft.gui.screen() == this && consumeStartupServer(startupServer)) {
               QuickPlay.connectStartupServer(this.minecraft, this, startupServer);
            }
         });
      } else if (!autoTestFired && net.lax1dude.eaglercraft.v1_8.internal.PlatformBootSignal.autoTestSp()) {
	         autoTestFired = true;
	         net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(this.minecraft, () -> {});
	      }
   }

   // Eagler headless autotest latch (init() re-runs on resize)
   private static boolean autoTestFired = false;
   private static boolean startupServerLoaded = false;
   private static boolean startupServerConsumed = false;
   private static @Nullable String startupServerPending = null;

   private static @Nullable String pendingStartupServer() {
      if (startupServerConsumed) {
         return null;
      }
      if (!startupServerLoaded) {
         startupServerLoaded = true;
         String value = net.lax1dude.eaglercraft.v1_8.EagRuntime.getConfiguration().getServerToJoin();
         startupServerPending = value == null || value.isBlank() ? null : value.trim();
      }
      return startupServerPending;
   }

   private static boolean consumeStartupServer(final String expected) {
      if (startupServerConsumed || startupServerPending == null || !startupServerPending.equals(expected)) {
         return false;
      }
      startupServerConsumed = true;
      startupServerPending = null;
      return true;
   }

   private java.util.List<net.minecraft.client.gui.components.events.GuiEventListener> eoOwn;

   private void eoTidy() {
      if (this.eoOwn == null) return;
      java.util.List<net.minecraft.client.gui.components.AbstractButton> extra = new java.util.ArrayList<>();
      for (net.minecraft.client.gui.components.events.GuiEventListener w : new java.util.ArrayList<>(this.children())) {
         if (this.eoOwn.contains(w)) continue;
         if (w instanceof net.minecraft.client.gui.components.AbstractButton b) extra.add(b);
         this.removeWidget(w);
      }
      this.eoOwn = null;
      eaglercraftonline.MenuWidgets.collect(false, extra);
   }

   private int getHorizontalPosition(final int currentButton, final int numberOfButtons, final int buttonWidth) {
      int totalWidth = numberOfButtons * buttonWidth + (numberOfButtons - 1) * 4;
      return this.width / 2 - totalWidth / 2 + (currentButton - 1) * (buttonWidth + 4);
   }

   private int createNormalMenuOptions(int topPos, final int spacing) {
      Button singleplayerButton = this.addRenderableWidget(
	         Button.builder(Component.translatable("menu.singleplayer"), var1 -> {
	            if (net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isActive()) {
	               net.lax1dude.eaglercraft.v1_8.mesh.MeshWorkerRuntime.prewarm();
	               net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.prewarmServerWorker();
	            }
	            if (net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isActive()
	                  && net.lax1dude.eaglercraft.v1_8.sp.internal.ClientPlatformSingleplayer.isServerWorkerModeRequested()
	                  && net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.getState()
	                     != net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.STATE_WORKER_IDLE) {
	               this.minecraft.gui.setScreen(
	                  new net.lax1dude.eaglercraft.v1_8.sp.gui.EaglerIntegratedServerStartupScreen(this)
	               );
	            } else {
	               this.minecraft.gui.setScreen(new SelectWorldScreen(this));
	            }
	         })
            .bounds(this.width / 2 - 100, topPos, 200, 20)
            .build()
      );
      if (SharedConstants.IS_RUNNING_IN_IDE) {
         this.addRenderableWidget(
            Button.builder(Component.literal("TW"), var1 -> CreateWorldScreen.testWorld(this.minecraft, () -> this.minecraft.gui.setScreen(this)))
               .bounds(singleplayerButton.getX() + singleplayerButton.getWidth() + 2, topPos, 20, 20)
               .build()
         );
      }

      Component multiplayerDisabledReason = this.getMultiplayerDisabledReason();
      boolean multiplayerAllowed = multiplayerDisabledReason == null;
      Tooltip tooltip = multiplayerDisabledReason != null ? Tooltip.create(multiplayerDisabledReason) : null;
      int var7;
      this.addRenderableWidget(Button.builder(Component.translatable("menu.multiplayer"), button -> {
         if (net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isActive()) {
            net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.prepareForRemoteMultiplayer();
         }
         Screen screen = this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
         this.minecraft.gui.setScreen(screen);
      }).bounds(this.width / 2 - 100, var7 = topPos + spacing, 200, 20).tooltip(tooltip).build()).active = multiplayerAllowed;
      this.addRenderableWidget(Button.builder(Component.literal("Realms"), b -> this.minecraft.gui.setScreen(new eaglercraftonline.RealmsScreen(this)))
         .bounds(this.width / 2 - 100, topPos + spacing * 2, 98, 20).build()).active = multiplayerAllowed;
      this.addRenderableWidget(Button.builder(Component.literal("Lunar Mods"), b -> {
         Screen s = eaglercraftonline.MenuWidgets.modsScreen.apply(this);
         if (s != null) this.minecraft.gui.setScreen(s);
      }).bounds(this.width / 2 + 2, topPos + spacing * 2, 98, 20).build());
      return var7 + spacing;
   }

   private @Nullable Component getMultiplayerDisabledReason() {
      if (this.minecraft.allowsMultiplayer()) {
         return null;
      } else if (this.minecraft.isNameBanned()) {
         return Component.translatable("title.multiplayer.disabled.banned.name");
      } else {
         BanDetails multiplayerBan = this.minecraft.multiplayerBan();
         if (multiplayerBan != null) {
            return multiplayerBan.expires() != null
               ? Component.translatable("title.multiplayer.disabled.banned.temporary")
               : Component.translatable("title.multiplayer.disabled.banned.permanent");
         } else {
            return Component.translatable("title.multiplayer.disabled");
         }
      }
   }

   private int createDemoMenuOptions(int topPos, final int spacing) {
      boolean demoWorldPresent = this.checkDemoWorldPresence();
      this.addRenderableWidget(
         Button.builder(
               Component.translatable("menu.playdemo"),
               button -> {
                  if (demoWorldPresent) {
                     this.minecraft.createWorldOpenFlows().openWorld("Demo_World", () -> this.minecraft.gui.setScreen(this));
                  } else {
                     this.minecraft
                        .createWorldOpenFlows()
                        .createFreshLevel(
                           "Demo_World", MinecraftServer.DEMO_SETTINGS, WorldOptions.DEMO_OPTIONS, WorldPresets::createNormalWorldDimensions, this
                        );
                  }
               }
            )
            .bounds(this.width / 2 - 100, topPos, 200, 20)
            .build()
      );
      int var5;
      Button resetDemoButton = this.addRenderableWidget(
         Button.builder(
               Component.translatable("menu.resetdemo"),
               button -> {
                  LevelStorageSource levelSource = this.minecraft.getLevelSource();

                  try (LevelStorageSource.LevelStorageAccess levelAccess = levelSource.createAccess("Demo_World")) {
                     if (levelAccess.hasWorldData()) {
                        this.minecraft
                           .gui
                           .setScreen(
                              new ConfirmScreen(
                                 this::confirmDemo,
                                 Component.translatable("selectWorld.deleteQuestion"),
                                 Component.translatable("selectWorld.deleteWarning", MinecraftServer.DEMO_SETTINGS.levelName()),
                                 Component.translatable("selectWorld.deleteButton"),
                                 CommonComponents.GUI_CANCEL
                              )
                           );
                     }
                  } catch (IOException e) {
                     SystemToast.onWorldAccessFailure(this.minecraft, "Demo_World");
                     LOGGER.warn("Failed to access demo world", e);
                  }
               }
            )
            .bounds(this.width / 2 - 100, var5 = topPos + spacing, 200, 20)
            .build()
      );
      resetDemoButton.active = demoWorldPresent;
      return var5;
   }

   private boolean checkDemoWorldPresence() {
      try (LevelStorageSource.LevelStorageAccess levelSource = this.minecraft.getLevelSource().createAccess("Demo_World")) {
         return levelSource.hasWorldData();
      } catch (IOException e) {
         SystemToast.onWorldAccessFailure(this.minecraft, "Demo_World");
         LOGGER.warn("Failed to read demo world data", e);
         return false;
      }
   }

   @Override
   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
      if (this.fadeInStart == 0L && this.fading) {
         this.fadeInStart = Util.getMillis();
      }

      float widgetFade = 1.0F;
      if (this.fading) {
         float fade = (float)(Util.getMillis() - this.fadeInStart) / 2000.0F;
         if (fade > 1.0F) {
            this.fading = false;
         } else {
            fade = Mth.clamp(fade, 0.0F, 1.0F);
            widgetFade = Mth.clampedMap(fade, 0.5F, 1.0F, 0.0F, 1.0F);
         }

         this.fadeWidgets(widgetFade);
      }

      this.extractPanorama(graphics, a);
      net.lunar.client.Lunar.renderTitleBackground(graphics, this.width, this.height); // LUNAR christmas menu
      super.extractRenderState(graphics, mouseX, mouseY, a);
      if (!net.lunar.client.Lunar.renderTitleLogo(graphics, this.width, this.height, widgetFade)) // LUNAR logo + credit
      this.logoRenderer.extractRenderState(graphics, this.width, this.logoRenderer.keepLogoThroughFade() ? 1.0F : widgetFade);
      if (this.splash != null && !this.minecraft.options.hideSplashTexts().get()) {
         this.splash.extractRenderState(graphics, this.width, this.font, widgetFade);
      }

      String versionString = "Minecraft " + SharedConstants.getCurrentVersion().name();
      if (this.minecraft.isDemo()) {
         versionString = versionString + " Demo";
      }

      if (Minecraft.checkModStatus().shouldReportAsModified()) {
         versionString = versionString + I18n.get("menu.modded");
      }

      String eoVersion = eaglercraftonline.EaglercraftOnlineBuild.versionLine();
      String eoPort = eaglercraftonline.EaglercraftOnlineBuild.PORT_LABEL;
      boolean eoNarrow = this.font.width(eoVersion) + this.font.width(COPYRIGHT_TEXT) > this.width - 8; // both lines don't fit side by side
      int eoY = this.height - (eoNarrow ? 20 : 10);
      graphics.text(this.font, eoVersion, 2, eoY, ARGB.white(widgetFade));
      String eoName = net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.getName();
      int eoAcc = this.height / 4 + 48 + 72 + 12 + 23;
      boolean eoLow = eoAcc + 9 > eoY; // a low window: the account goes above the logo
      int eoPortY = eoAcc + 9 > eoY - 10 ? 12 : eoY - 10; // the port line goes to the top left when it would be in the way
      if (eoLow) eoAcc = eoPort.isEmpty() ? 14 : 21;
      if (!eoPort.isEmpty()) graphics.text(this.font, eoPort, 2, eoPortY, 0xA0A0A0 | (int)(widgetFade * 255.0F) << 24);
      graphics.centeredText(this.font, "Current Account: " + eoName, this.width / 2, eoAcc, 0xB070C0 | (int)(widgetFade * 255.0F) << 24);
   }

   @Override
   public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
   }

   private void confirmDemo(final boolean result) {
      if (result) {
         try (LevelStorageSource.LevelStorageAccess levelSource = this.minecraft.getLevelSource().createAccess("Demo_World")) {
            levelSource.deleteLevel();
         } catch (IOException e) {
            SystemToast.onWorldDeleteFailure(this.minecraft, "Demo_World");
            LOGGER.warn("Failed to delete demo world", e);
         }
      }

      this.minecraft.gui.setScreen(this);
   }

   @Override
   public boolean canInterruptWithAnotherScreen() {
      return true;
   }
}

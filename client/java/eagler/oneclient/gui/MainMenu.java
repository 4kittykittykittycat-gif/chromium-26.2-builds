package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import eagler.oneclient.config.OCConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * The OneClient main menu, laid over Eaglercraft's own title screen (port of OneClientMenuScreen.kt).
 *
 * <p>The vanilla {@link TitleScreen} still builds its buttons; they carry Eaglercraft's
 * singleplayer worker, multiplayer and credits logic. {@link #decorate} hides them and adds the
 * OneClient buttons, which press the hidden vanilla ones.
 *
 * <p>Sizes are OneClient's dp values; {@link #unit} converts them to GUI pixels the way OneClient
 * does: {@code min(guiScale / 2 * 0.88, fit 1240x720 into the screen)}.
 */
public final class MainMenu {
   private static final float BASE_W = 1240;
   private static final float BASE_H = 720;
   private static final float COLUMN = 440;
   private static final float PILL_H = 48;
   private static final float GAP = 14;
   private static final float ROW_GAP = 15;
   private static final float LOGO = 96;
   private static final float WORD = 42;
   private static final float WIN_BTN = 44;

   private MainMenu() {
   }

   public static boolean enabled() {
      OneClient.init();
      return OneClient.core == null || !OneClient.core.vanillaMenu.get();
   }

   /** GUI pixels per OneClient dp. */
   static float unit(final int w, final int h) {
      float contain = Math.min(w / BASE_W, h / BASE_H);
      return Math.min(Ui.gs() / 2.0F * 0.88F, contain);
   }

   private static String key(final Button b) {
      Component msg = b.getMessage();
      return msg.getContents() instanceof TranslatableContents ? ((TranslatableContents)msg.getContents()).getKey() : "";
   }

   private static float contentTop(final int h, final float u) {
      float content = (LOGO + 16 + WORD * 1.2F + 48 + PILL_H * 4 + GAP * 3) * u;
      return Math.max(8, (h - content) / 2);
   }

   /** Called at the end of TitleScreen.init (both menus). */
   public static void decorate(final TitleScreen screen) {
      Minecraft mc = Minecraft.getInstance();
      int w = screen.width;
      int h = screen.height;
      List<GuiEventListener> kids = new ArrayList<>(screen.children());
      if (OneClient.core != null && !OneClient.core.setupDone.get()) {
         mc.execute(() -> {
            if (mc.gui.screen() == screen) mc.gui.setScreen(new SetupScreen(screen));
         });
      }
      if (!enabled()) {
         screen.oneclient$add(new GlassButton(w - 26, 4, 22, 22, Component.literal("OneClient Main Menu"), UiAssets.ICON_ONECLIENT, true, false, () -> {
            OneClient.core.vanillaMenu.set(false);
            OCConfig.flush();
            mc.gui.setScreen(new TitleScreen());
         }));
         return;
      }
      float u = unit(w, h);
      Button singleplayer = null, multiplayer = null, options = null, quit = null, copyright = null, realms = null, profile = null;
      List<SpriteIconButton> icons = new ArrayList<>();
      boolean demo = false;
      for (GuiEventListener l : kids) {
         if (l instanceof SpriteIconButton) {
            icons.add((SpriteIconButton)l);
            ((SpriteIconButton)l).visible = false;
            continue;
         }
         if (l instanceof PlainTextButton) {
            copyright = (Button)l;
            copyright.visible = false;
            continue;
         }
         if (!(l instanceof Button)) continue;
         Button b = (Button)l;
         String k = key(b);
         if ("menu.singleplayer".equals(k)) singleplayer = b;
         else if ("menu.multiplayer".equals(k)) multiplayer = b;
         else if ("menu.options".equals(k)) options = b;
         else if ("menu.quit".equals(k) || "menu.credits".equals(k)) quit = b;
         else if ("Realms".equals(b.getMessage().getString())) realms = b;
         else if ("Edit Profile".equals(b.getMessage().getString())) profile = b;
         else if ("menu.playdemo".equals(k) || "menu.resetdemo".equals(k)) demo = true;
         else continue;
         b.visible = false;
      }
      if (demo) {
         for (GuiEventListener l : kids) if (l instanceof Button) ((Button)l).visible = true;
         return;
      }
      int cw = Math.round(COLUMN * u);
      int x0 = (w - cw) / 2;
      int ph = Math.round(PILL_H * u);
      int gap = Math.round(GAP * u);
      float fs = Math.max(6.5F, 16 * u);
      float rad = Math.max(3, 9 * u);
      int y = Math.round(contentTop(h, u) + (LOGO + 16 + WORD * 1.2F + 48) * u);
      final Button sp = singleplayer, mp = multiplayer, op = options, qt = quit, cr = copyright, rl = realms, pr = profile;
      screen.oneclient$add(new GlassButton(x0, y, cw, ph, Component.translatable("menu.singleplayer"), UiAssets.ICON_SINGLEPLAYER, false, false, () -> press(sp)).radius(rad).fontSize(fs));
      y += ph + gap;
      GlassButton mpB = new GlassButton(x0, y, cw, ph, Component.translatable("menu.multiplayer"), UiAssets.ICON_MULTIPLAYER, false, false, () -> press(mp)).radius(rad).fontSize(fs);
      mpB.active = mp != null && mp.active;
      screen.oneclient$add(mpB);
      y += ph + gap;
      GlassButton rlB = new GlassButton(x0, y, cw, ph, Component.literal("Realms"), UiAssets.ICON_GLOBE, false, false, () -> press(rl)).radius(rad).fontSize(fs);
      rlB.active = rl != null && rl.active;
      screen.oneclient$add(rlB);
      y += ph + gap;
      int rg = Math.round(ROW_GAP * u);
      int half = (cw - rg) / 2;
      screen.oneclient$add(new GlassButton(x0, y, half, ph, Component.translatable("menu.options"), UiAssets.ICON_SETTINGS, false, false, () -> press(op)).radius(rad).fontSize(fs));
      screen.oneclient$add(new GlassButton(x0 + half + rg, y, cw - half - rg, ph, Component.literal("Mods"), UiAssets.ICON_MODS, false, false, () -> mc.gui.setScreen(new ModsScreen(screen))).radius(rad).fontSize(fs));
      // window controls, top right (OneClient: vanilla menu, fullscreen, quit)
      int wb = Math.max(14, Math.round(WIN_BTN * u));
      int pad = Math.max(4, Math.round(16 * u));
      int sp10 = Math.max(2, Math.round(10 * u));
      int bx = w - pad - wb;
      if (qt != null) {
         boolean credits = "menu.credits".equals(key(qt));
         screen.oneclient$add(new GlassButton(bx, pad, wb, wb, qt.getMessage(), credits ? UiAssets.ICON_INFO : UiAssets.ICON_CLOSE, true, !credits, () -> press(qt)).radius(rad));
         bx -= wb + sp10;
      }
      screen.oneclient$add(new GlassButton(bx, pad, wb, wb, Component.translatable("options.fullscreen"), UiAssets.ICON_FULLSCREEN, true, false, () -> {
         try {
            mc.getWindow().toggleFullScreen();
         } catch (Throwable t) {
            System.err.println("[OneClient] fullscreen toggle failed: " + t);
         }
      }).radius(rad));
      bx -= wb + sp10;
      screen.oneclient$add(new GlassButton(bx, pad, wb, wb, Component.literal("Vanilla Main Menu"), UiAssets.ICON_VANILLA, true, false, () -> {
         OneClient.core.vanillaMenu.set(true);
         OCConfig.flush();
         mc.gui.setScreen(new TitleScreen());
      }).radius(rad));
      // Eaglercraft's profile / language / accessibility buttons, restyled, top left
      int[] iconFor = {UiAssets.ICON_USER, UiAssets.ICON_GLOBE, UiAssets.ICON_EYE};
      int ix = pad;
      if (pr != null) {
         screen.oneclient$add(new GlassButton(ix, pad, wb, wb, Component.literal("Edit Profile"), UiAssets.ICON_USER, true, false, () -> press(pr)).radius(rad));
         ix += wb + sp10;
      }
      for (int i = 0; i < icons.size(); i++) {
         final SpriteIconButton s = icons.get(i);
         int ic = icons.size() == 3 ? iconFor[i] : iconFor[Math.min(2, i + 1)];
         screen.oneclient$add(new GlassButton(ix, pad, wb, wb, s.getMessage(), ic, true, false, () -> press(s)).radius(rad));
         ix += wb + sp10;
      }
      // footer
      float fsz = Math.max(5.5F, 13 * u);
      String copy = "Copyright Mojang AB. Do not distribute!";
      int tw = (int)Math.ceil(Ui.width(copy, fsz, Ui.REGULAR));
      int th = (int)Math.ceil(Ui.lineHeight(fsz, Ui.REGULAR));
      int fpad = Math.max(4, Math.round(24 * u));
      int fbot = Math.max(3, Math.round(18 * u));
      screen.oneclient$add(new TextLink(w - fpad - tw, h - fbot - th, tw, th, Component.literal(copy), fsz, 0x99FFFFFF, () -> press(cr)));
   }

   private static void press(final Button b) {
      if (b != null && b.active) b.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0));
   }

   /** Called from TitleScreen.extractRenderState after the panorama, before the widgets. */
   public static void renderBackdrop(final TitleScreen screen, final GuiGraphicsExtractor g) {
      int w = screen.width;
      int h = screen.height;
      float u = unit(w, h);
      g.blurBeforeThisStratum();
      Ui.image(g, Ui.OVERLAY, 0, 0, w, h, 640, 360, 0xFFFFFFFF);
      float top = contentTop(h, u);
      float logo = LOGO * u;
      float lx = (w - logo) / 2;
      Ui.logo(g, lx, top + 3 * u, logo, 0x33000000);
      Ui.logo(g, lx, top, logo, 0xFFFFFFFF);
      float word = WORD * u;
      float ww = Ui.tracked(null, "ONECLIENT", 0, 0, word, Ui.BRAND, 0, 2.5F / 42);
      float wx = (w - ww) / 2;
      float wy = top + logo + 16 * u;
      Ui.tracked(g, "ONECLIENT", wx, wy + 3 * u, word, Ui.BRAND, 0x33000000, 2.5F / 42);
      Ui.tracked(g, "ONECLIENT", wx, wy, word, Ui.BRAND, 0xFFFFFFFF, 2.5F / 42);
      // whose account it is, under the buttons
      float asz = Math.max(5.5F, 13 * u);
      String account = "Current Account: " + net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.getName();
      float ay = contentTop(h, u) + (LOGO + 16 + WORD * 1.2F + 48 + PILL_H * 4 + GAP * 3 + 10) * u + Ui.lineHeight(asz, Ui.REGULAR) / 2;
      Ui.textMid(g, account, (w - Ui.width(account, asz, Ui.REGULAR)) / 2, ay, asz, Ui.REGULAR, 0xCCFFFFFF);
      // footer: logo + ONECLIENT + platform
      float fpad = Math.max(4, 24 * u);
      float fbot = Math.max(3, 18 * u);
      float fsz = Math.max(5.5F, 13 * u);
      float flogo = Math.max(8, 25 * u);
      float fy = h - fbot - flogo;
      Ui.logo(g, fpad, fy, flogo, 0xFFFFFFFF);
      float tx = fpad + flogo + 8 * u;
      float cy = fy + flogo / 2;
      Ui.textMid(g, "ONECLIENT", tx, cy, fsz, Ui.BRAND, 0xFFFFFFFF);
      float bw = Ui.width("ONECLIENT", fsz, Ui.BRAND);
      Ui.textMid(g, OneClient.PLATFORM + " U" + eaglercraftonline.EaglercraftOnlineBuild.UPDATE, tx + bw + 6 * u, cy, fsz, Ui.REGULAR, 0x99FFFFFF);
      Ui.textMid(g, eaglercraftonline.EaglercraftOnlineBuild.PORT_LABEL, fpad, fy - Ui.lineHeight(fsz, Ui.REGULAR) / 2 - 1, fsz, Ui.REGULAR, 0x99FFFFFF);
   }
}

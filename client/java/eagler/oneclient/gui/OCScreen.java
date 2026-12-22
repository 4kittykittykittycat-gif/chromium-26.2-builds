package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import eagler.oneclient.config.OCConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;

/** The OneConfig window: themed frame, sidebar (MODS / PERSONALIZE), header, popups. */
public abstract class OCScreen extends Screen {
   public static final int NAV_ALL = 0;
   public static final int NAV_FAVORITES = 6;
   public static final int NAV_EDIT_HUD = 7;
   public static final int NAV_THEMES = 8;
   public static final int NAV_PROFILES = 9;
   private static final String[] NAV_LABELS = {"All Mods", "HUD", "PvP", "QoL", "Visual", "Utility", "Favorites", "Edit HUD", "Themes", "Profiles"};
   private static final int[] NAV_ICONS = {UiAssets.ICON_GRID, UiAssets.ICON_LAYOUT, UiAssets.ICON_SWORD, UiAssets.ICON_SPARKLE, UiAssets.ICON_EYE, UiAssets.ICON_TOOL, UiAssets.ICON_STAR, UiAssets.ICON_MOVE, UiAssets.ICON_PALETTE, UiAssets.ICON_USERS};
   private static long lastClosed;
   protected final Screen parent;
   protected float fx;
   protected float fy;
   protected float fw;
   protected float fh;
   protected float side;
   protected Popup popup;
   private long opened;
   private boolean contentFailed;

   protected OCScreen(final Screen parent, final Component title) {
      super(title);
      this.parent = parent;
   }

   public static String navLabel(final int nav) {
      return NAV_LABELS[nav];
   }

   @Override
   protected void init() {
      OneClient.init();
      this.fw = Math.min(this.width - 20, 640);
      this.fh = Math.min(this.height - 20, 400);
      this.fx = (this.width - this.fw) / 2.0F;
      this.fy = (this.height - this.fh) / 2.0F;
      this.side = Math.max(104, Math.min(138, this.fw * 0.22F));
      if (this.opened == 0) this.opened = System.nanoTime() - lastClosed < 250_000_000L ? 1 : System.nanoTime();
   }

   protected abstract int nav();

   protected abstract String title();

   protected abstract void renderContent(GuiGraphicsExtractor g, int mx, int my, float a);

   protected abstract boolean contentClicked(double mx, double my, int button);

   protected boolean contentScrolled(final double mx, final double my, final double amount) {
      return false;
   }

   protected float cx() {
      return this.fx + this.side + 12;
   }

   protected float cw() {
      return this.fw - this.side - 24;
   }

   protected float cy() {
      return this.fy + 36;
   }

   protected float ch() {
      return this.fh - 44;
   }

   /** Extra header controls (search box etc.) are drawn by subclasses right of the title. */
   protected void renderHeaderExtras(final GuiGraphicsExtractor g, final int mx, final int my) {
   }

   protected boolean headerClicked(final double mx, final double my) {
      return false;
   }

   protected float closeX() {
      return this.fx + this.fw - 12 - 16;
   }

   @Override
   public void extractRenderState(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      float open = this.opened <= 1 ? 1 : Anim.easeOut((System.nanoTime() - this.opened) / 2.2E8F);
      if (!Anim.enabled()) open = 1;
      Ui.alpha = open;
      g.pose().pushMatrix();
      if (open < 1) {
         float s = 0.965F + 0.035F * open;
         float pcx = this.fx + this.fw / 2, pcy = this.fy + this.fh / 2;
         g.pose().translate(pcx, pcy);
         g.pose().scale(s, s);
         g.pose().translate(-pcx, -pcy);
      }
      try {
         // window
         Ui.round(g, this.fx + 2, this.fy + 4, this.fw, this.fh, 11, 0x30000000);
         Ui.round(g, this.fx, this.fy, this.fw, this.fh, 10, t.page);
         Ui.round(g, this.fx, this.fy, this.side, this.fh, 10, t.sidebar, Ui.TL | Ui.BL);
         Ui.rect(g, this.fx + this.side - 0.5F, this.fy, 0.5F, this.fh, t.border);
         Ui.border(g, this.fx, this.fy, this.fw, this.fh, 10, t.border);
         this.renderSidebar(g, mx, my);
         // header
         Ui.textMid(g, Ui.ellipsize(this.title(), this.cw() * 0.45F, 11, Ui.SEMIBOLD), this.cx(), this.fy + 18, 11, Ui.SEMIBOLD, t.text);
         this.renderHeaderExtras(g, mx, my);
         boolean ch = Ui.in(mx, my, this.closeX(), this.fy + 10, 16, 16) && this.popup == null;
         float chv = Anim.hover("oc:close", ch);
         Ui.circle(g, this.closeX() + 8, this.fy + 18, 8, Theme.mix(t.component, 0xFFE5484D, chv));
         Ui.icon(g, UiAssets.ICON_X, this.closeX() + 4, this.fy + 14, 8, Theme.mix(t.text, 0xFFFFFFFF, chv));
         try {
            this.renderContent(g, this.popup == null ? mx : -1, this.popup == null ? my : -1, a);
         } catch (Throwable err) {
            if (!this.contentFailed) {
               this.contentFailed = true;
               System.err.println("[OneClient] " + this.getClass().getSimpleName() + " failed to draw: " + err);
               err.printStackTrace();
            }
            Ui.textMid(g, "Something went wrong drawing this page.", this.cx(), this.cy() + 20, 8, Ui.SEMIBOLD, t.text2);
         }
      } finally {
         g.pose().popMatrix();
      }
      super.extractRenderState(g, mx, my, a);
      if (this.popup != null) {
         try {
            this.popup.render(g, mx, my);
         } catch (Throwable err) {
            System.err.println("[OneClient] popup failed to draw: " + err);
            this.popup = null;
         }
      }
      Ui.alpha = 1;
   }

   private void renderSidebar(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      float x = this.fx + 9;
      Ui.logo(g, x, this.fy + 11, 14, t.text);
      Ui.tracked(g, "ONECLIENT", x + 18, this.fy + 18 - Ui.lineHeight(8.5F, Ui.BRAND) / 2 + 0.5F, 8.5F, Ui.BRAND, t.text, 0.06F);
      float y = this.fy + 36;
      y = this.section(g, "MODS", y);
      for (int i = 0; i <= NAV_FAVORITES; i++) y = this.navItem(g, mx, my, i, y);
      y += 6;
      y = this.section(g, "PERSONALIZE", y);
      for (int i = NAV_EDIT_HUD; i <= NAV_PROFILES; i++) y = this.navItem(g, mx, my, i, y);
      // profile chip at the bottom
      float by = this.fy + this.fh - 24;
      boolean hov = Ui.in(mx, my, x - 3, by - 3, this.side - 12, 18) && this.popup == null;
      float hv = Anim.hover("oc:prof", hov);
      if (hv > 0) Ui.round(g, x - 3, by - 3, this.side - 12, 18, 5, Theme.hover(hv));
      try {
         if (this.minecraft.player != null) PlayerFaceExtractor.extractRenderState(g, this.minecraft.player.getSkin(), (int)x, (int)by, 12);
         else PlayerFaceExtractor.extractRenderState(g, DefaultPlayerSkin.getDefaultSkin(), (int)x, (int)by, 12);
      } catch (Throwable ignored) {
         Ui.circle(g, x + 6, by + 6, 6, Theme.accent());
      }
      String name = this.minecraft.getUser().getName();
      Ui.textMid(g, Ui.ellipsize(name, this.side - 40, 7, Ui.SEMIBOLD), x + 16, by + 3.5F, 7, Ui.SEMIBOLD, t.text);
      Ui.textMid(g, Ui.ellipsize(OCConfig.activeProfile(), this.side - 40, 6, Ui.REGULAR), x + 16, by + 10, 6, Ui.REGULAR, t.text2);
   }

   private float section(final GuiGraphicsExtractor g, final String label, final float y) {
      Ui.tracked(g, label, this.fx + 12, y, 6, Ui.SEMIBOLD, Theme.cur().text2, 0.1F);
      return y + 10;
   }

   /** Row pitch of the sidebar: 18 normally, tighter on short windows so everything fits. */
   private float navStep() {
      int rows = NAV_PROFILES + 1;
      return Math.max(12.5F, Math.min(18.0F, (this.fh - 36 - 10 - 6 - 10 - 30) / rows));
   }

   private float navItem(final GuiGraphicsExtractor g, final int mx, final int my, final int i, final float y) {
      Theme t = Theme.cur();
      float x = this.fx + 6;
      float w = this.side - 12;
      float h = this.navStep() - 2;
      boolean sel = i == this.nav();
      boolean hov = Ui.in(mx, my, x, y, w, h) && this.popup == null;
      float hv = Anim.hover("oc:nav" + i, hov);
      float sv = Anim.to("oc:navsel" + i, sel ? 1 : 0, 14);
      if (sv > 0) Ui.round(g, x, y, w, h, 5, Theme.withAlpha(Theme.accent(), 0.16F * sv));
      if (hv > 0 && !sel) Ui.round(g, x, y, w, h, 5, Theme.hover(hv));
      int col = Theme.mix(hov ? t.text : Theme.mix(t.text, t.text2, 0.35F), Theme.accent(), sv);
      Ui.icon(g, NAV_ICONS[i], x + 6, y + h / 2 - 4.5F, 9, col);
      Ui.textMid(g, NAV_LABELS[i], x + 20, y + h / 2, 7.5F, Ui.SEMIBOLD, col);
      return y + this.navStep();
   }

   private int navAt(final double mx, final double my) {
      float x = this.fx + 6;
      float w = this.side - 12;
      float y = this.fy + 46;
      float step = this.navStep();
      for (int i = 0; i <= NAV_FAVORITES; i++) {
         if (Ui.in(mx, my, x, y, w, step - 2)) return i;
         y += step;
      }
      y += 16;
      for (int i = NAV_EDIT_HUD; i <= NAV_PROFILES; i++) {
         if (Ui.in(mx, my, x, y, w, step - 2)) return i;
         y += step;
      }
      return -1;
   }

   protected void openNav(final int i) {
      Screen root = this.rootParent();
      if (i == NAV_EDIT_HUD) {
         this.minecraft.gui.setScreen(new HudEditorScreen(this));
      } else if (i == NAV_THEMES) {
         this.minecraft.gui.setScreen(new ThemesScreen(root));
      } else if (i == NAV_PROFILES) {
         this.minecraft.gui.setScreen(new ProfilesScreen(root));
      } else {
         ModsScreen.lastNav = i;
         this.minecraft.gui.setScreen(new ModsScreen(root));
      }
   }

   @Override
   public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
      double mx = event.x(), my = event.y();
      if (this.popup != null) {
         if (!this.popup.click(mx, my, event.button())) this.popup = null;
         return true;
      }
      if (super.mouseClicked(event, doubleClick)) return true;
      if (Ui.in(mx, my, this.closeX(), this.fy + 10, 16, 16)) {
         Ui.click();
         this.closeAll();
         return true;
      }
      if (Ui.in(mx, my, this.fx, this.fy, this.side, this.fh)) {
         int n = this.navAt(mx, my);
         if (n >= 0 && n != this.nav()) {
            Ui.click();
            this.openNav(n);
         } else if (Ui.in(mx, my, this.fx + 6, this.fy + this.fh - 27, this.side - 12, 18)) {
            Ui.click();
            this.minecraft.gui.setScreen(new ProfilesScreen(this.rootParent()));
         }
         return true;
      }
      if (this.headerClicked(mx, my)) return true;
      return this.contentClicked(mx, my, event.button());
   }

   @Override
   public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
      if (this.popup != null) {
         this.popup.drag(event.x(), event.y());
         return true;
      }
      return super.mouseDragged(event, dx, dy);
   }

   @Override
   public boolean mouseReleased(final MouseButtonEvent event) {
      if (this.popup != null) this.popup.release();
      return super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(final double x, final double y, final double sx, final double sy) {
      if (this.popup instanceof DropdownPopup) return ((DropdownPopup)this.popup).scrolled(sy);
      if (this.popup != null) return true;
      return this.contentScrolled(x, y, sy);
   }

   @Override
   public boolean keyPressed(final KeyEvent event) {
      if (this.popup != null) {
         if (event.isEscape()) {
            this.popup = null;
            return true;
         }
         boolean used = this.popup.key(event);
         if (this.popup instanceof TextPrompt && event.isConfirmation()) this.popup = null;
         return used || true;
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(final CharacterEvent event) {
      if (this.popup != null) return this.popup.chr(event);
      return super.charTyped(event);
   }

   /** The screen the OneClient menus were opened from. */
   protected Screen rootParent() {
      Screen p = this.parent;
      for (int guard = 0; guard < 16; guard++) {
         if (p instanceof OCScreen) p = ((OCScreen)p).parent;
         else if (p instanceof HudEditorScreen) p = ((HudEditorScreen)p).parent();
         else break;
      }
      return p;
   }

   protected void closeAll() {
      OCConfig.flush();
      lastClosed = 0;
      this.minecraft.gui.setScreen(this.rootParent());
   }

   @Override
   public void onClose() {
      OCConfig.flush();
      this.minecraft.gui.setScreen(this.parent);
   }

   @Override
   public void removed() {
      lastClosed = System.nanoTime();
      OCConfig.flush();
   }
}

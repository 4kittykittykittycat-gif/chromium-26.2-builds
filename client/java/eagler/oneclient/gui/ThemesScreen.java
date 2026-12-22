package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** OneConfig's theme picker plus shortcuts to OneClient's own settings and setup. */
public final class ThemesScreen extends OCScreen {
   private static final float GAP = 8;

   public ThemesScreen(final Screen parent) {
      super(parent, Component.literal("Themes"));
   }

   @Override
   protected int nav() {
      return NAV_THEMES;
   }

   @Override
   protected String title() {
      return "Themes";
   }

   private int cols() {
      return Math.max(2, (int)((this.cw() + GAP) / (110 + GAP)));
   }

   private float cardW() {
      return (this.cw() - GAP * (this.cols() - 1)) / this.cols();
   }

   private float cardH() {
      return this.cardW() * 108 / 168 + 18;
   }

   @Override
   protected void renderContent(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      int cur = OneClient.core.theme.get();
      float x = this.cx(), y = this.cy();
      int cols = this.cols();
      float cw = this.cardW(), ch = this.cardH();
      for (int i = 0; i < Theme.ALL.length; i++) {
         Theme th = Theme.ALL[i];
         float cx = x + (i % cols) * (cw + GAP);
         float cy = y + (i / cols) * (ch + GAP);
         boolean hov = Ui.in(mx, my, cx, cy, cw, ch);
         float hv = Anim.hover("th:" + i, hov);
         Ui.round(g, cx, cy, cw, ch, 7, t.chip);
         if (hv > 0) Ui.round(g, cx, cy, cw, ch, 7, Theme.hover(hv));
         float iw = cw - 8;
         float ih = iw * 108 / 168;
         Ui.image(g, th.thumb, cx + 4, cy + 4, iw, ih, 168, 108, 0xFFFFFFFF);
         Ui.textMid(g, Ui.ellipsize(th.name, cw - 22, 7.5F, Ui.SEMIBOLD), cx + 7, cy + ch - 8, 7.5F, Ui.SEMIBOLD, t.text);
         if (i == cur) {
            Ui.border(g, cx, cy, cw, ch, 7, Theme.accent());
            Ui.circle(g, cx + cw - 10, cy + ch - 8, 5, Theme.accent());
            Ui.icon(g, UiAssets.ICON_CHECK, cx + cw - 13.5F, cy + ch - 11.5F, 7, t.accentText);
         }
      }
      int rows = (Theme.ALL.length + cols - 1) / cols;
      float by = y + rows * (ch + GAP) + 4;
      this.button(g, mx, my, "OneClient Settings", UiAssets.ICON_GEAR, x, by, 0);
      this.button(g, mx, my, "Run Setup Again", UiAssets.ICON_REFRESH, x + 112, by, 1);
   }

   private void button(final GuiGraphicsExtractor g, final int mx, final int my, final String label, final int icon, final float x, final float y, final int id) {
      Theme t = Theme.cur();
      boolean hov = Ui.in(mx, my, x, y, 106, 18);
      float hv = Anim.hover("th:btn" + id, hov);
      Ui.round(g, x, y, 106, 18, 5, t.component);
      if (hv > 0) Ui.round(g, x, y, 106, 18, 5, Theme.hover(hv));
      Ui.border(g, x, y, 106, 18, 5, t.border);
      Ui.icon(g, icon, x + 7, y + 5, 8, t.text);
      Ui.textMid(g, label, x + 20, y + 9, 7.5F, Ui.SEMIBOLD, t.text);
   }

   @Override
   protected boolean contentClicked(final double mx, final double my, final int button) {
      float x = this.cx(), y = this.cy();
      int cols = this.cols();
      float cw = this.cardW(), ch = this.cardH();
      for (int i = 0; i < Theme.ALL.length; i++) {
         float cx = x + (i % cols) * (cw + GAP);
         float cy = y + (i / cols) * (ch + GAP);
         if (Ui.in(mx, my, cx, cy, cw, ch)) {
            Ui.click();
            OneClient.core.theme.set(i);
            return true;
         }
      }
      int rows = (Theme.ALL.length + cols - 1) / cols;
      float by = y + rows * (ch + GAP) + 4;
      if (Ui.in(mx, my, x, by, 106, 18)) {
         Ui.click();
         this.minecraft.gui.setScreen(new ModSettingsScreen(this, OneClient.core));
         return true;
      }
      if (Ui.in(mx, my, x + 112, by, 106, 18)) {
         Ui.click();
         this.minecraft.gui.setScreen(new SetupScreen(this));
         return true;
      }
      return false;
   }
}

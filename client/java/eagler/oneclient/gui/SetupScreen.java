package eagler.oneclient.gui;

import eagler.oneclient.Module;
import eagler.oneclient.OneClient;
import eagler.oneclient.config.OCConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * OneClient's first-launch setup: welcome, pick your mod categories, pick a theme, Install.
 * Selected categories get their default mods turned on; the others are turned off.
 */
public final class SetupScreen extends Screen {
   private static final String[] CAT_DESC = {
      "FPS, CPS, coordinates, keystrokes, armor and potion HUDs",
      "Toggle sprint, custom crosshair, freelook, hitboxes",
      "Zoom, chat tweaks, scrolling, tooltips and more",
      "Time, weather, fullbright, particles, animations",
      "Auto text, nick hider, Hypixel AutoTip and info tools"};
   private final Screen parent;
   private int step;
   private final boolean[] picked = {true, true, true, true, false};
   private long stepStart = System.nanoTime();

   public SetupScreen(final Screen parent) {
      super(Component.literal("OneClient Setup"));
      this.parent = parent;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   private float pw() { return Math.min(this.width - 30, 420); }
   private float ph() { return Math.min(this.height - 30, 270); }
   private float px() { return (this.width - this.pw()) / 2; }
   private float py() { return (this.height - this.ph()) / 2; }

   @Override
   public void extractRenderState(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      Ui.alpha = Anim.enabled() ? Anim.easeOut((System.nanoTime() - this.stepStart) / 2.5E8F) : 1;
      float x = this.px(), y = this.py(), w = this.pw(), h = this.ph();
      Ui.round(g, x + 2, y + 4, w, h, 12, 0x30000000);
      Ui.round(g, x, y, w, h, 11, t.page);
      Ui.border(g, x, y, w, h, 11, t.border);
      // step dots
      for (int i = 0; i < 3; i++) Ui.round(g, x + w / 2 - 17 + i * 12, y + h - 12, i == this.step ? 10 : 4, 4, 2, i == this.step ? Theme.accent() : Theme.withAlpha(t.text2, 0.5F));
      if (this.step == 0) {
         Ui.logo(g, x + w / 2 - 22, y + h * 0.18F, 44, t.text);
         float wy = y + h * 0.18F + 52;
         float ww = Ui.tracked(null, "ONECLIENT", 0, 0, 18, Ui.BRAND, 0, 0.06F);
         Ui.tracked(g, "ONECLIENT", x + (w - ww) / 2, wy, 18, Ui.BRAND, t.text, 0.06F);
         Ui.textCenter(g, "The client for everyone, now in your browser.", x + w / 2, wy + 34, 8, Ui.REGULAR, t.text2);
         Ui.textCenter(g, "Pick what you want and OneClient sets it up for you.", x + w / 2, wy + 46, 8, Ui.REGULAR, t.text2);
         this.primary(g, mx, my, "Get Started", x + w / 2 - 50, y + h - 44, 100);
      } else if (this.step == 1) {
         Ui.text(g, "What do you want OneClient to set up?", x + 16, y + 14, 11, Ui.SEMIBOLD, t.text);
         Ui.text(g, "You can change any mod later in the Mods menu.", x + 16, y + 30, 7.5F, Ui.REGULAR, t.text2);
         float cy = y + 46;
         Module.Category[] cats = Module.Category.values();
         float rowH = Math.min(30, (h - 46 - 52) / cats.length);
         for (int i = 0; i < cats.length; i++) {
            float ry = cy + i * rowH;
            boolean hov = Ui.in(mx, my, x + 14, ry, w - 28, rowH - 4);
            float hv = Anim.hover("su:c" + i, hov);
            Ui.round(g, x + 14, ry, w - 28, rowH - 4, 6, t.chip);
            if (hv > 0) Ui.round(g, x + 14, ry, w - 28, rowH - 4, 6, Theme.hover(hv));
            if (this.picked[i]) Ui.border(g, x + 14, ry, w - 28, rowH - 4, 6, Theme.accent());
            Ui.icon(g, ModIcons.categoryIcon(cats[i]), x + 22, ry + (rowH - 4) / 2 - 5, 10, this.picked[i] ? Theme.accent() : t.text2);
            int count = 0;
            for (Module m : OneClient.modules()) if (m.category == cats[i]) count++;
            Ui.textMid(g, cats[i].label + "  (" + count + " mods)", x + 40, ry + (rowH - 4) / 2 - 4, 8, Ui.SEMIBOLD, t.text);
            Ui.textMid(g, Ui.ellipsize(CAT_DESC[i], w - 100, 6.5F, Ui.REGULAR), x + 40, ry + (rowH - 4) / 2 + 5, 6.5F, Ui.REGULAR, t.text2);
            Controls.toggle(g, "su:t" + i, x + w - 28 - Controls.SWITCH_W, ry + (rowH - 4 - Controls.SWITCH_H) / 2, this.picked[i], hov);
         }
         this.secondary(g, mx, my, "Back", x + 16, y + h - 34, 70);
         this.primary(g, mx, my, "Next", x + w - 86, y + h - 34, 70);
      } else {
         Ui.text(g, "Choose a theme", x + 16, y + 14, 11, Ui.SEMIBOLD, t.text);
         Ui.text(g, "More themes and a custom accent are under Themes.", x + 16, y + 30, 7.5F, Ui.REGULAR, t.text2);
         int[] shown = {0, 1, 5, 6};
         float cw = (w - 32 - 3 * 8) / 4;
         float ch = cw * 108 / 168 + 14;
         for (int k = 0; k < shown.length; k++) {
            int i = shown[k];
            float cx = x + 16 + k * (cw + 8), cy = y + 50;
            boolean hov = Ui.in(mx, my, cx, cy, cw, ch);
            Ui.round(g, cx, cy, cw, ch, 6, t.chip);
            if (hov) Ui.round(g, cx, cy, cw, ch, 6, Theme.hover(1));
            Ui.image(g, Theme.ALL[i].thumb, cx + 3, cy + 3, cw - 6, (cw - 6) * 108 / 168, 168, 108, 0xFFFFFFFF);
            Ui.textMid(g, Ui.ellipsize(Theme.ALL[i].name, cw - 6, 6.5F, Ui.SEMIBOLD), cx + 4, cy + ch - 6, 6.5F, Ui.SEMIBOLD, t.text);
            if (OneClient.core.theme.get() == i) Ui.border(g, cx, cy, cw, ch, 6, Theme.accent());
         }
         this.secondary(g, mx, my, "Back", x + 16, y + h - 34, 70);
         this.primary(g, mx, my, "Install", x + w - 86, y + h - 34, 70);
      }
      if (this.step > 0) {
         boolean sk = Ui.in(mx, my, x + w - 40, y + 12, 30, 12);
         Ui.textRight(g, "Skip", x + w - 14, y + 18, 7.5F, Ui.SEMIBOLD, sk ? t.text : t.text2);
      }
      Ui.alpha = 1;
      super.extractRenderState(g, mx, my, a);
   }

   private void primary(final GuiGraphicsExtractor g, final int mx, final int my, final String label, final float x, final float y, final float w) {
      boolean hov = Ui.in(mx, my, x, y, w, 20);
      Ui.round(g, x, y, w, 20, 6, Theme.mix(Theme.accent(), 0xFFFFFFFF, hov ? 0.12F : 0));
      Ui.textCenter(g, label, x + w / 2, y + 10, 8, Ui.SEMIBOLD, Theme.cur().accentText);
   }

   private void secondary(final GuiGraphicsExtractor g, final int mx, final int my, final String label, final float x, final float y, final float w) {
      Theme t = Theme.cur();
      boolean hov = Ui.in(mx, my, x, y, w, 20);
      Ui.round(g, x, y, w, 20, 6, t.component);
      if (hov) Ui.round(g, x, y, w, 20, 6, Theme.hover(1));
      Ui.border(g, x, y, w, 20, 6, t.border);
      Ui.textCenter(g, label, x + w / 2, y + 10, 8, Ui.SEMIBOLD, t.text);
   }

   private void go(final int s) {
      this.step = s;
      this.stepStart = System.nanoTime();
   }

   @Override
   public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
      double mx = event.x(), my = event.y();
      float x = this.px(), y = this.py(), w = this.pw(), h = this.ph();
      if (this.step > 0 && Ui.in(mx, my, x + w - 40, y + 12, 30, 12)) {
         Ui.click();
         this.finish(false);
         return true;
      }
      if (this.step == 0) {
         if (Ui.in(mx, my, x + w / 2 - 50, y + h - 44, 100, 20)) {
            Ui.click();
            this.go(1);
         }
         return true;
      }
      if (Ui.in(mx, my, x + 16, y + h - 34, 70, 20)) {
         Ui.click();
         this.go(this.step - 1);
         return true;
      }
      if (Ui.in(mx, my, x + w - 86, y + h - 34, 70, 20)) {
         Ui.click();
         if (this.step == 1) this.go(2);
         else this.finish(true);
         return true;
      }
      if (this.step == 1) {
         Module.Category[] cats = Module.Category.values();
         float rowH = Math.min(30, (h - 46 - 52) / cats.length);
         for (int i = 0; i < cats.length; i++) {
            if (Ui.in(mx, my, x + 14, y + 46 + i * rowH, w - 28, rowH - 4)) {
               Ui.click();
               this.picked[i] = !this.picked[i];
               return true;
            }
         }
      } else {
         int[] shown = {0, 1, 5, 6};
         float cw = (w - 32 - 3 * 8) / 4;
         float ch = cw * 108 / 168 + 14;
         for (int k = 0; k < shown.length; k++) {
            if (Ui.in(mx, my, x + 16 + k * (cw + 8), y + 50, cw, ch)) {
               Ui.click();
               OneClient.core.theme.set(shown[k]);
               return true;
            }
         }
      }
      return true;
   }

   private void finish(final boolean install) {
      if (install) {
         for (Module m : OneClient.modules()) {
            if (!m.canDisable()) continue;
            boolean want = this.picked[m.category.ordinal()] && m.enabledByDefault();
            if (m.on() != want) m.enabled.set(want);
         }
      }
      OneClient.core.setupDone.set(true);
      OCConfig.flush();
      this.minecraft.gui.setScreen(this.parent);
   }
}

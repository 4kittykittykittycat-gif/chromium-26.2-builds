package eagler.oneclient.gui;

import eagler.oneclient.Module;
import eagler.oneclient.OneClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** The OneConfig mods page: a searchable grid of mod cards. */
public final class ModsScreen extends OCScreen {
   static int lastNav = NAV_ALL;
   private static String search = "";
   private boolean searchFocused;
   private float scroll;
   private final List<Module> shown = new ArrayList<>();
   private static final float GAP = 8;

   public ModsScreen(final Screen parent) {
      super(parent, Component.literal("OneClient Mods"));
   }

   @Override
   protected int nav() {
      return lastNav;
   }

   @Override
   protected String title() {
      return navLabel(lastNav);
   }

   private int cols() {
      return Math.max(2, (int)((this.cw() + GAP) / (104 + GAP)));
   }

   private float cardW() {
      int c = this.cols();
      return (this.cw() - GAP * (c - 1)) / c;
   }

   private float cardH() {
      return this.cardW() * 0.5F + 20;
   }

   private void filter() {
      this.shown.clear();
      Module.Category cat = lastNav >= 1 && lastNav <= 5 ? Module.Category.values()[lastNav - 1] : null;
      String q = search.trim().toLowerCase(Locale.ROOT);
      List<Module> favs = new ArrayList<>();
      List<Module> rest = new ArrayList<>();
      for (Module m : OneClient.modules()) {
         if (cat != null && m.category != cat) continue;
         if (lastNav == NAV_FAVORITES && !m.favorite.get()) continue;
         if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q) && !m.origin.toLowerCase(Locale.ROOT).contains(q) && !m.description.toLowerCase(Locale.ROOT).contains(q)) continue;
         (m.favorite.get() ? favs : rest).add(m);
      }
      favs.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
      rest.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
      this.shown.addAll(favs);
      this.shown.addAll(rest);
   }

   private float contentHeight() {
      int rows = (this.shown.size() + this.cols() - 1) / this.cols();
      return rows * (this.cardH() + GAP);
   }

   private void clampScroll() {
      float max = Math.max(0, this.contentHeight() - this.ch());
      this.scroll = Math.max(0, Math.min(max, this.scroll));
   }

   private float searchX() {
      return this.closeX() - 8 - this.searchW();
   }

   private float searchW() {
      return Math.min(150, this.cw() * 0.42F);
   }

   @Override
   protected void renderHeaderExtras(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      float sx = this.searchX(), sw = this.searchW(), sy = this.fy + 10;
      boolean hov = Ui.in(mx, my, sx, sy, sw, 16);
      float hv = Anim.hover("mods:search", hov || this.searchFocused);
      Ui.round(g, sx, sy, sw, 16, 8, t.component);
      if (hv > 0) Ui.round(g, sx, sy, sw, 16, 8, Theme.hover(hv));
      Ui.border(g, sx, sy, sw, 16, 8, this.searchFocused ? Theme.accent() : t.border);
      Ui.icon(g, UiAssets.ICON_SEARCH, sx + 6, sy + 4, 8, t.text2);
      String shownText = search.isEmpty() && !this.searchFocused ? "Search mods..." : search;
      String clipped = Ui.ellipsize(shownText, sw - 26, 7.5F, Ui.REGULAR);
      Ui.textMid(g, clipped, sx + 17, sy + 8, 7.5F, Ui.REGULAR, search.isEmpty() && !this.searchFocused ? t.text2 : t.text);
      if (this.searchFocused && System.currentTimeMillis() / 500 % 2 == 0) {
         float cxp = sx + 17 + Ui.width(clipped, 7.5F, Ui.REGULAR) + 0.5F;
         Ui.rect(g, cxp, sy + 4, 0.75F, 8, t.text);
      }
   }

   @Override
   protected boolean headerClicked(final double mx, final double my) {
      if (Ui.in(mx, my, this.searchX(), this.fy + 10, this.searchW(), 16)) {
         this.searchFocused = true;
         return true;
      }
      this.searchFocused = false;
      return false;
   }

   @Override
   protected void renderContent(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      this.filter();
      this.clampScroll();
      float x = this.cx(), top = this.cy(), h = this.ch();
      int cols = this.cols();
      float cw = this.cardW(), chh = this.cardH();
      float sc = Anim.to("mods:scroll" + lastNav, this.scroll, 20);
      Ui.scissor(g, x - 2, top, this.cw() + 4, h);
      for (int i = 0; i < this.shown.size(); i++) {
         Module m = this.shown.get(i);
         float cx = x + (i % cols) * (cw + GAP);
         float cy = top + (i / cols) * (chh + GAP) - sc;
         if (cy + chh < top || cy > top + h) continue;
         boolean inView = my >= top && my < top + h;
         this.card(g, m, cx, cy, cw, chh, mx, my, inView);
      }
      if (this.shown.isEmpty()) {
         String msg = lastNav == NAV_FAVORITES && search.isEmpty() ? "No favorites yet. Right-click a mod to star it." : "No mods match \"" + search + "\"";
         Ui.textCenter(g, msg, x + this.cw() / 2, top + 30, 8, Ui.REGULAR, t.text2);
      }
      g.disableScissor();
      float content = this.contentHeight();
      if (content > h) {
         float barH = Math.max(16, h * h / content);
         float barY = top + (h - barH) * (sc / (content - h));
         Ui.round(g, this.fx + this.fw - 6, barY, 3, barH, 1.5F, Theme.withAlpha(t.text2, 0.5F));
      }
   }

   private void card(final GuiGraphicsExtractor g, final Module m, final float x, final float y, final float w, final float h, final int mx, final int my, final boolean inView) {
      Theme t = Theme.cur();
      float bar = 20;
      float top = h - bar;
      boolean hovTop = inView && Ui.in(mx, my, x, y, w, top);
      boolean hovBar = inView && Ui.in(mx, my, x, y + top, w, bar);
      String k = "card:" + m.id;
      float hv = Anim.hover(k, hovTop || hovBar);
      float on = Anim.to(k + ":on", m.on() ? 1 : 0, 14);
      float lift = hv * 1.0F;
      float yy = y - lift;
      // icon area
      Ui.round(g, x, yy, w, top, 7, t.card, Ui.TL | Ui.TR);
      Ui.image(g, Ui.CARD_GLOW, x, yy, w, top, 128, 128, t.light ? 0x26FFFFFF : 0x0DFFFFFF);
      if (hv > 0) Ui.round(g, x, yy, w, top, 7, Theme.hover(hv * 0.8F), Ui.TL | Ui.TR);
      float is = Math.min(top - 12, 30);
      ModIcons.draw(g, m, x + (w - is) / 2, yy + (top - is) / 2, is, t.text);
      // favourite star + settings gear on hover
      if (m.favorite.get() || hv > 0.01F) {
         int sc = m.favorite.get() ? 0xFFF5C542 : Theme.withAlpha(t.text2, hv);
         Ui.icon(g, m.favorite.get() ? UiAssets.ICON_STAR_FILL : UiAssets.ICON_STAR, x + w - 13, yy + 5, 8, sc);
      }
      if (m.hasSettings() && hv > 0.01F) Ui.icon(g, UiAssets.ICON_GEAR, x + 5, yy + 5, 8, Theme.withAlpha(t.text2, hv));
      // name bar: accent when enabled
      int barCol = Theme.mix(t.component, Theme.accent(), m.canDisable() ? on : 1);
      Ui.round(g, x, yy + top, w, bar, 7, barCol, Ui.BL | Ui.BR);
      if (hovBar) Ui.round(g, x, yy + top, w, bar, 7, 0x14FFFFFF, Ui.BL | Ui.BR);
      int txt = Theme.mix(t.text, t.accentText, m.canDisable() ? on : 1);
      float nameMax = w - (m.canDisable() ? 36 : 14);
      Ui.textMid(g, Ui.ellipsize(m.name, nameMax, 7.5F, Ui.SEMIBOLD), x + 7, yy + top + bar / 2, 7.5F, Ui.SEMIBOLD, txt);
      if (m.canDisable()) {
         float sx = x + w - Controls.SWITCH_W - 6;
         float sy = yy + top + (bar - Controls.SWITCH_H) / 2;
         // on the accent bar the switch is drawn white-on-translucent so it stays visible
         float kk = on;
         int trk = Theme.mix(t.light ? 0xFFB9BFCF : 0xFF3A454F, 0x66FFFFFF, kk);
         Ui.round(g, sx, sy, Controls.SWITCH_W, Controls.SWITCH_H, Controls.SWITCH_H / 2, trk);
         float d = Controls.SWITCH_H - 3;
         Ui.circle(g, sx + 1.5F + (Controls.SWITCH_W - d - 3) * kk + d / 2, sy + Controls.SWITCH_H / 2, d / 2, 0xFFFFFFFF);
      }
   }

   @Override
   protected boolean contentClicked(final double mx, final double my, final int button) {
      float x = this.cx(), top = this.cy();
      if (my < top || my >= top + this.ch()) return false;
      int cols = this.cols();
      float cw = this.cardW(), chh = this.cardH();
      for (int i = 0; i < this.shown.size(); i++) {
         float cx = x + (i % cols) * (cw + GAP);
         float cy = top + (i / cols) * (chh + GAP) - this.scroll;
         if (!Ui.in(mx, my, cx, cy, cw, chh)) continue;
         Module m = this.shown.get(i);
         Ui.click();
         if (button == 1 || Ui.in(mx, my, cx + cw - 16, cy + 2, 14, 12)) {
            m.favorite.toggle();
         } else if (my >= cy + chh - 20 && m.canDisable()) {
            m.enabled.toggle();
         } else {
            this.minecraft.gui.setScreen(new ModSettingsScreen(this, m));
         }
         return true;
      }
      return false;
   }

   @Override
   protected boolean contentScrolled(final double mx, final double my, final double amount) {
      this.scroll -= (float)amount * 30;
      this.clampScroll();
      return true;
   }

   @Override
   public boolean keyPressed(final KeyEvent event) {
      if (this.popup == null && this.searchFocused) {
         if (event.isEscape() || event.isConfirmation()) {
            this.searchFocused = false;
            return true;
         }
         if (event.key() == 259) {
            if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            this.scroll = 0;
            return true;
         }
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(final CharacterEvent event) {
      if (this.popup != null) return super.charTyped(event);
      if (!event.isAllowedChatCharacter()) return false;
      this.searchFocused = true;
      if (search.length() < 32) search = search + event.codepointAsString();
      this.scroll = 0;
      return true;
   }
}

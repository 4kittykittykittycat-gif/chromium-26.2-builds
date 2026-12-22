package eagler.oneclient.gui;

import com.mojang.blaze3d.platform.InputConstants;
import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** One mod's OneConfig page: option cards in two columns, grouped under headings. */
public final class ModSettingsScreen extends OCScreen {
   private static final float CARD_H = 30;
   private static final float HEAD_H = 16;
   private static final float GAP = 6;
   private final Module module;
   private float scroll;
   private Setting.Slider dragSlider;
   private float dragX;
   private float dragW;
   private Setting.Key listening;
   private Setting.Text editing;
   private final List<float[]> boxes = new ArrayList<>();
   private final List<Object> items = new ArrayList<>();

   public ModSettingsScreen(final Screen parent, final Module module) {
      super(parent, Component.literal(module.name));
      this.module = module;
   }

   @Override
   protected int nav() {
      return this.module instanceof HudModule && this.parent instanceof HudEditorScreen ? NAV_EDIT_HUD : this.module.category.ordinal() + 1;
   }

   @Override
   protected String title() {
      return "";
   }

   private static String keyName(final int code) {
      if (code < 0) return "None";
      try {
         return InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
      } catch (Throwable t) {
         return "Key " + code;
      }
   }

   // ------------------------------------------------------------------------- layout

   private float listTop() {
      return this.cy() + 16;
   }

   private float listH() {
      return this.ch() - 16;
   }

   /** Lays out headings and option cards; fills items/boxes (x, y, w, h relative to scroll 0). */
   private float layout() {
      this.items.clear();
      this.boxes.clear();
      float x = this.cx(), w = this.cw();
      boolean two = w >= 340;
      float colW = two ? (w - GAP) / 2 : w;
      float y = 0;
      String group = null;
      int col = 0;
      for (Setting s : this.module.visibleSettings()) {
         if (!s.group.equals(group)) {
            if (col == 1) {
               y += CARD_H + GAP;
               col = 0;
            }
            group = s.group;
            if (!group.isEmpty()) {
               this.items.add(group);
               this.boxes.add(new float[]{x, y, w, HEAD_H});
               y += HEAD_H;
            }
         }
         float cx = x + (two ? col * (colW + GAP) : 0);
         this.items.add(s);
         this.boxes.add(new float[]{cx, y, colW, CARD_H});
         if (two && col == 0) {
            col = 1;
         } else {
            col = 0;
            y += CARD_H + GAP;
         }
      }
      if (col == 1) y += CARD_H + GAP;
      return y;
   }

   private void clampScroll(final float content) {
      this.scroll = Math.max(0, Math.min(Math.max(0, content - this.listH()), this.scroll));
   }

   // ------------------------------------------------------------------------- render

   @Override
   protected void renderHeaderExtras(final GuiGraphicsExtractor g, final int mx, final int my) {
      Theme t = Theme.cur();
      float x = this.cx();
      boolean bh = Ui.in(mx, my, x - 2, this.fy + 10, 16, 16);
      float bhv = Anim.hover("ms:back", bh);
      Ui.circle(g, x + 6, this.fy + 18, 8, Theme.mix(t.component, Theme.accent(), bhv));
      Ui.icon(g, UiAssets.ICON_CHEVRON_LEFT, x + 2, this.fy + 14, 8, Theme.mix(t.text, t.accentText, bhv));
      String crumb = navLabel(this.module.category.ordinal() + 1);
      float cw = Ui.width(crumb, 8, Ui.REGULAR);
      Ui.textMid(g, crumb, x + 19, this.fy + 18, 8, Ui.REGULAR, t.text2);
      Ui.icon(g, UiAssets.ICON_CHEVRON_RIGHT, x + 21 + cw, this.fy + 15, 6, t.text2);
      Ui.textMid(g, Ui.ellipsize(this.module.name, this.cw() * 0.4F, 11, Ui.SEMIBOLD), x + 30 + cw, this.fy + 18, 11, Ui.SEMIBOLD, t.text);
      float rx = this.closeX() - 8;
      if (this.module.canDisable()) {
         rx -= Controls.SWITCH_W;
         Controls.toggle(g, "ms:on:" + this.module.id, rx, this.fy + 12.5F, this.module.on(), Ui.in(mx, my, rx, this.fy + 12, Controls.SWITCH_W, 12));
         rx -= 8;
      }
      float resetW = Ui.width("Reset", 7.5F, Ui.SEMIBOLD);
      rx -= resetW;
      boolean rh = Ui.in(mx, my, rx - 2, this.fy + 11, resetW + 4, 14);
      Ui.textMid(g, "Reset", rx, this.fy + 18, 7.5F, Ui.SEMIBOLD, rh ? 0xFFE5484D : t.text2);
      if (this.module instanceof HudModule) {
         float ew = Ui.width("Edit Position", 7.5F, Ui.SEMIBOLD);
         float ex = rx - 10 - ew;
         boolean eh = Ui.in(mx, my, ex - 2, this.fy + 11, ew + 4, 14);
         Ui.textMid(g, "Edit Position", ex, this.fy + 18, 7.5F, Ui.SEMIBOLD, eh ? Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.3F) : Theme.accent());
      }
   }

   @Override
   protected void renderContent(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      String sub = this.module.description + (this.module.origin.equals(this.module.name) ? "" : "   Ported from " + this.module.origin);
      Ui.text(g, Ui.ellipsize(sub, this.cw(), 7, Ui.REGULAR), this.cx(), this.cy() - 2, 7, Ui.REGULAR, t.text2);
      float content = this.layout();
      this.clampScroll(content);
      float sc = Anim.to("ms:scroll", this.scroll, 20);
      float top = this.listTop(), h = this.listH();
      Ui.scissor(g, this.cx() - 2, top, this.cw() + 4, h);
      if (this.items.isEmpty()) Ui.text(g, "This mod has no settings. Use the switch to turn it on or off.", this.cx(), top + 6, 8, Ui.REGULAR, t.text2);
      for (int i = 0; i < this.items.size(); i++) {
         float[] b = this.boxes.get(i);
         float y = top + b[1] - sc;
         if (y + b[3] < top || y > top + h) continue;
         Object it = this.items.get(i);
         if (it instanceof String) {
            Ui.tracked(g, ((String)it).toUpperCase(), b[0] + 2, y + 4, 6.5F, Ui.SEMIBOLD, t.text2, 0.08F);
         } else {
            boolean inView = my >= top && my < top + h;
            this.card(g, (Setting)it, b[0], y, b[2], b[3], inView ? mx : -1, inView ? my : -1);
         }
      }
      g.disableScissor();
      if (content > h) {
         float barH = Math.max(16, h * h / content);
         float barY = top + (h - barH) * (sc / (content - h));
         Ui.round(g, this.fx + this.fw - 6, barY, 3, barH, 1.5F, Theme.withAlpha(t.text2, 0.5F));
      }
   }

   private float controlW(final Setting s) {
      if (s instanceof Setting.Bool) return Controls.SWITCH_W;
      if (s instanceof Setting.Slider) return 96;
      if (s instanceof Setting.Choice) return 86;
      if (s instanceof Setting.Color) return 26;
      if (s instanceof Setting.Key) return 66;
      if (s instanceof Setting.Text) return 96;
      return 0;
   }

   private void card(final GuiGraphicsExtractor g, final Setting s, final float x, final float y, final float w, final float h, final int mx, final int my) {
      Theme t = Theme.cur();
      String k = "opt:" + s.key();
      boolean hov = Ui.in(mx, my, x, y, w, h);
      float hv = Anim.hover(k, hov);
      Ui.round(g, x, y, w, h, 6, t.chip);
      if (hv > 0) Ui.round(g, x, y, w, h, 6, Theme.hover(hv * 0.7F));
      float cw = this.controlW(s);
      float textW = w - cw - 22;
      boolean hasDesc = !s.description.isEmpty();
      Ui.textMid(g, Ui.ellipsize(s.name, textW, 7.5F, Ui.SEMIBOLD), x + 8, y + (hasDesc ? 10.5F : h / 2), 7.5F, Ui.SEMIBOLD, t.text);
      if (hasDesc) Ui.textMid(g, Ui.ellipsize(s.description, textW, 6.5F, Ui.REGULAR), x + 8, y + 20.5F, 6.5F, Ui.REGULAR, t.text2);
      float rx = x + w - 8;
      float cy = y + h / 2;
      if (s instanceof Setting.Bool) {
         Controls.toggle(g, k, rx - Controls.SWITCH_W, cy - Controls.SWITCH_H / 2, ((Setting.Bool)s).get(), hov);
      } else if (s instanceof Setting.Slider) {
         Setting.Slider sl = (Setting.Slider)s;
         float tw = 64;
         float tx = rx - tw - 4;
         Controls.slider(g, k, tx, cy, tw, sl.fraction(), Theme.accent(), sl == this.dragSlider);
         String v = sl.display();
         Ui.textRight(g, v, tx - 8, cy, 7, Ui.REGULAR, t.text2);
      } else if (s instanceof Setting.Choice) {
         Setting.Choice c = (Setting.Choice)s;
         float bw = 86;
         Controls.pill(g, k, rx - bw, cy - 7, bw, 14, c.label(), UiAssets.ICON_CHEVRON_DOWN, Ui.in(mx, my, rx - bw, cy - 7, bw, 14), this.popup instanceof DropdownPopup && this.dropdownFor == s);
      } else if (s instanceof Setting.Color) {
         Controls.swatch(g, rx - 26, cy - 6.5F, 26, 13, ((Setting.Color)s).get(), Ui.in(mx, my, rx - 26, cy - 6.5F, 26, 13));
      } else if (s instanceof Setting.Key) {
         Setting.Key kk = (Setting.Key)s;
         boolean active = kk == this.listening;
         float bw = 66;
         Controls.pill(g, k, rx - bw, cy - 7, bw, 14, active ? "Press a key..." : keyName(kk.get()), -1, Ui.in(mx, my, rx - bw, cy - 7, bw, 14), active);
      } else if (s instanceof Setting.Text) {
         Setting.Text tx = (Setting.Text)s;
         boolean active = tx == this.editing;
         float bw = 96;
         String v = tx.get();
         while (Ui.width(v, 7, Ui.REGULAR) > bw - 12 && v.length() > 0) v = v.substring(1);
         Controls.pill(g, k, rx - bw, cy - 7, bw, 14, v + (active && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : ""), -1, Ui.in(mx, my, rx - bw, cy - 7, bw, 14), active);
      }
   }

   private Setting dropdownFor;

   // ------------------------------------------------------------------------- input

   @Override
   protected boolean headerClicked(final double mx, final double my) {
      float x = this.cx();
      this.listening = null;
      this.editing = null;
      if (Ui.in(mx, my, x - 2, this.fy + 10, 16, 16)) {
         Ui.click();
         this.onClose();
         return true;
      }
      float rx = this.closeX() - 8;
      if (this.module.canDisable()) {
         rx -= Controls.SWITCH_W;
         if (Ui.in(mx, my, rx - 2, this.fy + 10, Controls.SWITCH_W + 4, 16)) {
            Ui.click();
            this.module.enabled.toggle();
            return true;
         }
         rx -= 8;
      }
      float resetW = Ui.width("Reset", 7.5F, Ui.SEMIBOLD);
      rx -= resetW;
      if (Ui.in(mx, my, rx - 2, this.fy + 11, resetW + 4, 14)) {
         Ui.click();
         for (Setting s : this.module.visibleSettings()) s.reset();
         return true;
      }
      if (this.module instanceof HudModule) {
         float ew = Ui.width("Edit Position", 7.5F, Ui.SEMIBOLD);
         if (Ui.in(mx, my, rx - 10 - ew - 2, this.fy + 11, ew + 4, 14)) {
            Ui.click();
            this.minecraft.gui.setScreen(new HudEditorScreen(this));
            return true;
         }
      }
      return false;
   }

   @Override
   protected boolean contentClicked(final double mx, final double my, final int button) {
      float top = this.listTop();
      if (my < top || my >= top + this.listH()) return false;
      this.layout();
      for (int i = 0; i < this.items.size(); i++) {
         Object it = this.items.get(i);
         if (!(it instanceof Setting)) continue;
         float[] b = this.boxes.get(i);
         float y = top + b[1] - this.scroll;
         if (Ui.in(mx, my, b[0], y, b[2], b[3])) return this.clickCard((Setting)it, mx, my, button, b[0], y, b[2], b[3]);
      }
      return false;
   }

   private boolean clickCard(final Setting s, final double mx, final double my, final int button, final float x, final float y, final float w, final float h) {
      float rx = x + w - 8;
      float cy = y + h / 2;
      if (button == 1) {
         s.reset();
         return true;
      }
      if (s instanceof Setting.Bool) {
         Ui.click();
         ((Setting.Bool)s).toggle();
      } else if (s instanceof Setting.Slider) {
         float tw = 64;
         float tx = rx - tw - 4;
         if (Ui.in(mx, my, tx - 6, cy - 7, tw + 12, 14)) {
            this.dragSlider = (Setting.Slider)s;
            this.dragX = tx;
            this.dragW = tw;
            this.dragSlider.setFraction(Math.max(0, Math.min(1, (mx - tx) / tw)));
         }
      } else if (s instanceof Setting.Choice) {
         final Setting.Choice c = (Setting.Choice)s;
         float bw = 86;
         if (Ui.in(mx, my, rx - bw, cy - 7, bw, 14)) {
            Ui.click();
            this.dropdownFor = c;
            this.popup = new DropdownPopup(rx - bw, cy + 9, bw, c.options, c.get(), c::set, this.height);
         }
      } else if (s instanceof Setting.Color) {
         if (Ui.in(mx, my, rx - 30, cy - 9, 30, 18)) {
            Ui.click();
            this.popup = new ColorPickerPopup((Setting.Color)s, rx, cy + 10, this.width, this.height);
         }
      } else if (s instanceof Setting.Key) {
         if (Ui.in(mx, my, rx - 66, cy - 7, 66, 14)) {
            Ui.click();
            this.listening = (Setting.Key)s;
         }
      } else if (s instanceof Setting.Text) {
         if (Ui.in(mx, my, rx - 96, cy - 7, 96, 14)) this.editing = (Setting.Text)s;
      }
      return true;
   }

   @Override
   public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
      if (this.popup == null && this.dragSlider != null) {
         this.dragSlider.setFraction(Math.max(0, Math.min(1, (event.x() - this.dragX) / this.dragW)));
         return true;
      }
      return super.mouseDragged(event, dx, dy);
   }

   @Override
   public boolean mouseReleased(final MouseButtonEvent event) {
      this.dragSlider = null;
      return super.mouseReleased(event);
   }

   @Override
   protected boolean contentScrolled(final double mx, final double my, final double amount) {
      this.scroll -= (float)amount * 30;
      return true;
   }

   @Override
   public boolean keyPressed(final KeyEvent event) {
      if (this.popup == null && this.listening != null) {
         int k = event.key();
         if (event.isEscape()) this.listening = null;
         else if (k == 259 || k == 261) {
            this.listening.set(-1);
            this.listening = null;
         } else {
            this.listening.set(k);
            this.listening = null;
         }
         return true;
      }
      if (this.popup == null && this.editing != null) {
         if (event.isEscape() || event.isConfirmation()) {
            this.editing = null;
         } else if (event.key() == 259) {
            String v = this.editing.get();
            if (!v.isEmpty()) this.editing.set(v.substring(0, v.length() - 1));
         }
         return true;
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(final CharacterEvent event) {
      if (this.popup == null && this.editing != null) {
         if (event.isAllowedChatCharacter()) this.editing.set(this.editing.get() + event.codepointAsString());
         return true;
      }
      return super.charTyped(event);
   }
}

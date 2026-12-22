package eagler.oneclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** OneClient's buttons: GLASS (main menu "glass" pills), PRIMARY (accent) and SECONDARY. */
public final class GlassButton extends AbstractButton {
   public static final int GLASS = 0;
   public static final int PRIMARY = 1;
   public static final int SECONDARY = 2;
   private final int icon;
   private final Runnable action;
   private final boolean danger;
   private final boolean iconOnly;
   private final int style;
   private float radius = 6;
   private float fontSize = 8;
   private final String animKey;

   public GlassButton(final int x, final int y, final int w, final int h, final Component label, final int icon, final boolean iconOnly, final boolean danger, final Runnable action) {
      this(x, y, w, h, label, icon, iconOnly, danger, GLASS, action);
   }

   public GlassButton(final int x, final int y, final int w, final int h, final Component label, final int icon, final boolean iconOnly, final boolean danger, final int style, final Runnable action) {
      super(x, y, w, h, label);
      this.icon = icon;
      this.action = action;
      this.danger = danger;
      this.iconOnly = iconOnly;
      this.style = style;
      this.animKey = "gb:" + System.identityHashCode(this);
      if (iconOnly) this.setTooltip(Tooltip.create(label));
   }

   public GlassButton radius(final float r) {
      this.radius = r;
      return this;
   }

   public GlassButton fontSize(final float s) {
      this.fontSize = s;
      return this;
   }

   @Override
   public void onPress(final InputWithModifiers input) {
      this.action.run();
   }

   @Override
   public void playDownSound(final net.minecraft.client.sounds.SoundManager soundManager) {
      if (eagler.oneclient.OneClient.core == null || eagler.oneclient.OneClient.core.menuSounds.get()) super.playDownSound(soundManager);
   }

   @Override
   protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
      float x = this.getX(), y = this.getY(), w = this.getWidth(), h = this.getHeight();
      float hv = Anim.hover(this.animKey, this.isHoveredOrFocused() && this.active);
      float saved = Ui.alpha;
      Ui.alpha = saved * this.alpha;
      Theme t = Theme.cur();
      int fg;
      if (this.style == PRIMARY) {
         Ui.round(g, x, y, w, h, this.radius, Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.12F * hv));
         fg = t.accentText;
      } else if (this.style == SECONDARY) {
         Ui.round(g, x, y, w, h, this.radius, t.component);
         if (hv > 0) Ui.round(g, x, y, w, h, this.radius, Theme.hover(hv));
         Ui.border(g, x, y, w, h, this.radius, t.border);
         fg = t.text;
      } else {
         // glass: translucent white over the blurred panorama, with a soft rim light
         int base = Theme.mix(0x26FFFFFF, this.danger ? 0xD9E5484D : 0x4DFFFFFF, hv);
         Ui.round(g, x, y, w, h, this.radius, base);
         Ui.round(g, x, y, w, Math.min(h / 2, this.radius + 2), this.radius, 0x0FFFFFFF, Ui.TL | Ui.TR);
         Ui.border(g, x, y, w, h, this.radius, Theme.mix(0x33FFFFFF, 0x66FFFFFF, hv));
         fg = 0xFFFFFFFF;
      }
      if (!this.active) fg = Theme.withAlpha(fg, 0.45F);
      float iconSize = Math.min(h * 0.46F, 14);
      if (this.iconOnly) {
         Ui.icon(g, this.icon, x + (w - iconSize) / 2, y + (h - iconSize) / 2, iconSize, fg);
      } else {
         String label = this.getMessage().getString();
         float tw = Ui.width(label, this.fontSize, Ui.SEMIBOLD);
         float total = (this.icon >= 0 ? iconSize + 6 : 0) + tw;
         float cx = x + (w - total) / 2;
         if (this.icon >= 0) {
            Ui.icon(g, this.icon, cx, y + (h - iconSize) / 2, iconSize, fg);
            cx += iconSize + 6;
         }
         Ui.textMid(g, label, cx, y + h / 2, this.fontSize, Ui.SEMIBOLD, fg);
      }
      Ui.alpha = saved;
   }

   @Override
   protected void updateWidgetNarration(final NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}

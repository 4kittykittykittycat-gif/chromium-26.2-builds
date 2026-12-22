package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import eagler.oneclient.config.OCConfig;
import eagler.oneclient.hud.HudModule;
import eagler.oneclient.hud.HudRenderer;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * OneConfig HUD editor: drag elements, snap to screen edges, the centre and other elements'
 * edges/centres (guides are drawn while snapping), scroll to resize, arrows to nudge,
 * right-click for settings. Each element re-anchors to its nearest screen region on drop.
 */
public final class HudEditorScreen extends Screen {
   private static final int SNAP = 4;
   private final Screen parent;
   private HudModule dragging;
   private HudModule selected;
   private double offX;
   private double offY;
   private int guideX = -1;
   private int guideY = -1;
   private boolean snapping = true;

   public HudEditorScreen(final Screen parent) {
      super(Component.literal("Edit HUD"));
      this.parent = parent;
   }

   public Screen parent() {
      return this.parent;
   }

   @Override
   protected void init() {
      OneClient.init();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
      if (this.minecraft.level == null) super.extractBackground(g, mouseX, mouseY, a);
      else g.fill(0, 0, this.width, this.height, 0x38000000);
   }

   private int bx(final HudModule h) { return h.screenX(this.width); }
   private int by(final HudModule h) { return h.screenY(this.height); }

   private HudModule at(final double mx, final double my) {
      List<HudModule> huds = OneClient.huds();
      for (int i = huds.size() - 1; i >= 0; i--) {
         HudModule h = huds.get(i);
         if (h.on() && Ui.in(mx, my, this.bx(h), this.by(h), h.scaledW(), h.scaledH())) return h;
      }
      return null;
   }

   // toolbar: four buttons centred at the top
   private static final String[] TOOLS = {"Mods", "Snapping", "Reset", "Done"};
   private static final int[] TOOL_ICONS = {UiAssets.ICON_GRID, UiAssets.ICON_MAGNET, UiAssets.ICON_REFRESH, UiAssets.ICON_CHECK};

   private float toolX(final int i) {
      float total = 4 * 62 + 3 * 4;
      return (this.width - total) / 2 + i * 66;
   }

   @Override
   public void extractRenderState(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      int cxl = this.width / 2, cyl = this.height / 2;
      Ui.rect(g, cxl, 0, 0.5F, this.height, 0x22FFFFFF);
      Ui.rect(g, 0, cyl, this.width, 0.5F, 0x22FFFFFF);
      if (this.dragging != null) {
         if (this.guideX >= 0) Ui.rect(g, this.guideX, 0, 0.75F, this.height, Theme.accent());
         if (this.guideY >= 0) Ui.rect(g, 0, this.guideY, this.width, 0.75F, Theme.accent());
      }
      HudModule hovered = this.dragging != null ? this.dragging : this.at(mx, my);
      for (HudModule h : OneClient.huds()) {
         if (!h.on()) continue;
         HudRenderer.drawOne(g, this.minecraft, h, this.width, this.height, true);
         int x = this.bx(h), y = this.by(h), w = h.scaledW(), hh = h.scaledH();
         boolean hot = h == hovered || h == this.selected;
         Ui.border(g, x - 1, y - 1, w + 2, hh + 2, 1.5F, hot ? Theme.accent() : 0x66FFFFFF);
         if (hot) {
            String label = h.name + "   " + Math.round(h.scaleF() * 100) + "%   " + h.anchorName();
            float lw = Ui.width(label, 6.5F, Ui.SEMIBOLD) + 8;
            float ly = y - 13 >= 0 ? y - 13 : y + hh + 3;
            Ui.round(g, x - 1, ly, lw, 11, 3, Theme.accent());
            Ui.textMid(g, label, x + 3, ly + 5.5F, 6.5F, Ui.SEMIBOLD, t.accentText);
         }
      }
      // toolbar
      Ui.round(g, this.toolX(0) - 4, 4, 4 * 62 + 3 * 4 + 8, 24, 8, Theme.withAlpha(t.popup, 0.92F));
      Ui.border(g, this.toolX(0) - 4, 4, 4 * 62 + 3 * 4 + 8, 24, 8, t.border);
      for (int i = 0; i < 4; i++) {
         float x = this.toolX(i);
         boolean hov = Ui.in(mx, my, x, 8, 62, 16);
         boolean on = i == 1 && this.snapping;
         float hv = Anim.hover("he:t" + i, hov);
         int bg = i == 3 ? Theme.accent() : on ? Theme.withAlpha(Theme.accent(), 0.25F) : t.component;
         Ui.round(g, x, 8, 62, 16, 5, bg);
         if (hv > 0) Ui.round(g, x, 8, 62, 16, 5, Theme.hover(hv));
         int fg = i == 3 ? t.accentText : on ? Theme.accent() : t.text;
         Ui.icon(g, TOOL_ICONS[i], x + 6, 12, 8, fg);
         Ui.textMid(g, TOOLS[i], x + 18, 16, 7, Ui.SEMIBOLD, fg);
      }
      String hint = "Drag to move  •  Scroll to resize  •  Arrows to nudge  •  Right-click for settings";
      Ui.textCenter(g, hint, this.width / 2.0F, this.height - 10, 6.5F, Ui.REGULAR, 0xCCFFFFFF);
      super.extractRenderState(g, mx, my, a);
   }

   @Override
   public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
      double mx = event.x(), my = event.y();
      for (int i = 0; i < 4; i++) {
         if (Ui.in(mx, my, this.toolX(i), 8, 62, 16)) {
            Ui.click();
            if (i == 0) this.minecraft.gui.setScreen(new ModsScreen(this.parent instanceof OCScreen ? ((OCScreen)this.parent).rootParent() : this.parent));
            else if (i == 1) this.snapping = !this.snapping;
            else if (i == 2) for (HudModule h : OneClient.huds()) {
               h.anchorX.reset();
               h.anchorY.reset();
               h.offX.reset();
               h.offY.reset();
               h.scale.reset();
            }
            else this.onClose();
            return true;
         }
      }
      HudModule h = this.at(mx, my);
      this.selected = h;
      if (h == null) return false;
      if (event.button() == 1) {
         Ui.click();
         this.minecraft.gui.setScreen(new ModSettingsScreen(this, h));
         return true;
      }
      if (event.button() == 0) {
         this.dragging = h;
         this.offX = mx - this.bx(h);
         this.offY = my - this.by(h);
         return true;
      }
      return false;
   }

   /** Snap one axis: candidates are screen edges/centre and other elements' edges/centres. */
   private int snap(final int pos, final int size, final int screen, final boolean xAxis) {
      if (!this.snapping) return pos;
      int best = pos;
      int bestD = SNAP + 1;
      int guide = -1;
      int[] own = {pos, pos + size / 2, pos + size};
      java.util.List<Integer> lines = new java.util.ArrayList<>();
      lines.add(0);
      lines.add(screen / 2);
      lines.add(screen);
      for (HudModule o : OneClient.huds()) {
         if (o == this.dragging || !o.on()) continue;
         int s = xAxis ? this.bx(o) : this.by(o);
         int len = xAxis ? o.scaledW() : o.scaledH();
         lines.add(s);
         lines.add(s + len / 2);
         lines.add(s + len);
      }
      for (int line : lines) {
         for (int k = 0; k < 3; k++) {
            int d = Math.abs(own[k] - line);
            if (d < bestD) {
               bestD = d;
               best = pos + (line - own[k]);
               guide = line;
            }
         }
      }
      if (xAxis) this.guideX = guide;
      else this.guideY = guide;
      return best;
   }

   @Override
   public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
      HudModule h = this.dragging;
      if (h == null) return super.mouseDragged(event, dx, dy);
      int w = h.scaledW(), hh = h.scaledH();
      int nx = this.snap((int)Math.round(event.x() - this.offX), w, this.width, true);
      int ny = this.snap((int)Math.round(event.y() - this.offY), hh, this.height, false);
      nx = Math.max(0, Math.min(this.width - w, nx));
      ny = Math.max(0, Math.min(this.height - hh, ny));
      h.moveTo(nx, ny, this.width, this.height);
      return true;
   }

   @Override
   public boolean mouseReleased(final MouseButtonEvent event) {
      this.dragging = null;
      this.guideX = -1;
      this.guideY = -1;
      return super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(final double x, final double y, final double sx, final double sy) {
      HudModule h = this.at(x, y);
      if (h == null) h = this.selected;
      if (h == null) return false;
      h.scale.set(h.scale.get() + (sy > 0 ? 0.05 : -0.05));
      return true;
   }

   @Override
   public boolean keyPressed(final KeyEvent event) {
      if (this.selected != null && (event.isLeft() || event.isRight() || event.isUp() || event.isDown())) {
         int step = event.hasShiftDown() ? 10 : 1;
         int x = this.bx(this.selected) + (event.isLeft() ? -step : event.isRight() ? step : 0);
         int y = this.by(this.selected) + (event.isUp() ? -step : event.isDown() ? step : 0);
         this.selected.moveTo(Math.max(0, x), Math.max(0, y), this.width, this.height);
         return true;
      }
      return super.keyPressed(event);
   }

   @Override
   public void onClose() {
      OCConfig.flush();
      this.minecraft.gui.setScreen(this.parent);
   }
}

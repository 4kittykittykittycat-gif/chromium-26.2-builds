package eagler.oneclient.hud;

import eagler.oneclient.OneClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws the enabled HUD elements (and screen tints) on top of the vanilla HUD. */
public final class HudRenderer {
   private HudRenderer() {
   }

   public static void render(final GuiGraphicsExtractor g, final Minecraft mc) {
      if (mc.player == null) return;
      if (OneClient.damageTint != null && OneClient.damageTint.on()) OneClient.damageTint.render(g, mc);
      if (mc.debugEntries != null && mc.getDebugOverlay().showDebugScreen()) return;
      g.nextStratum();
      int gw = g.guiWidth();
      int gh = g.guiHeight();
      List<HudModule> huds = OneClient.huds();
      for (int i = 0; i < huds.size(); i++) {
         HudModule h = huds.get(i);
         if (!h.on() || !h.shouldRender(mc)) continue;
         drawOne(g, mc, h, gw, gh, false);
      }
   }

   /** Draws one element at its configured spot; returns nothing, updates lastW/lastH. */
   public static void drawOne(final GuiGraphicsExtractor g, final Minecraft mc, final HudModule h, final int gw, final int gh, final boolean preview) {
      float s = h.scaleF();
      int x = h.screenX(gw);
      int y = h.screenY(gh);
      g.pose().pushMatrix();
      g.pose().translate((float)x, (float)y);
      g.pose().scale(s, s);
      int size;
      try {
         size = h.draw(g, mc, preview);
      } catch (Throwable t) {
         // One broken element must never take the game down (e.g. an item preview on the
         // title screen before item components are bound). Show a labelled box instead.
         if (!h.drawFailed) {
            h.drawFailed = true;
            System.err.println("[OneClient] HUD element " + h.id + " failed to draw: " + t);
         }
         int w = mc.font.width(h.name) + 8;
         if (preview) {
            g.fill(0, 0, w, 16, 0x66000000);
            g.text(mc.font, h.name, 4, 4, 0xFFAAAAAA, false);
         }
         size = (w << 16) | 16;
      } finally {
         g.pose().popMatrix();
      }
      h.lastW = size >>> 16;
      h.lastH = size & 0xFFFF;
   }
}

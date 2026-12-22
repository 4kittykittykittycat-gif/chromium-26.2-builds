package eagler.oneclient.gui;

import eagler.oneclient.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Mod icons (from each mod's Modrinth page), with the category icon as a fallback. */
public final class ModIcons {
   private ModIcons() {
   }

   private static int index(final String id) {
      String[] ids = UiAssets.MOD_ICON_IDS;
      for (int i = 0; i < ids.length; i++) if (ids[i].equals(id)) return i;
      return -1;
   }

   public static int categoryIcon(final Module.Category c) {
      switch (c) {
         case HUD: return UiAssets.ICON_LAYOUT;
         case PVP: return UiAssets.ICON_SWORD;
         case QOL: return UiAssets.ICON_SPARKLE;
         case VISUAL: return UiAssets.ICON_EYE;
         default: return UiAssets.ICON_TOOL;
      }
   }

   public static void draw(final GuiGraphicsExtractor g, final Module m, final float x, final float y, final float size, final int fallbackColor) {
      int i = index(m.id);
      if (i < 0 && m instanceof eagler.oneclient.hud.HudModule) i = index("evergreenhud");
      if (i < 0 || UiAssets.MOD_ICON_SIZES.length == 0) {
         if (m.id.equals("oneclient")) Ui.logo(g, x, y, size, fallbackColor);
         else Ui.icon(g, categoryIcon(m.category), x + size * 0.15F, y + size * 0.15F, size * 0.7F, fallbackColor);
         return;
      }
      int phys = Math.max(1, Math.round(size * Ui.gs()));
      int b = UiAssets.MOD_ICON_SIZES[0];
      for (int s : UiAssets.MOD_ICON_SIZES) if (Math.abs(s - phys) < Math.abs(b - phys)) b = s;
      Identifier tex = Identifier.withDefaultNamespace("textures/oneclient/mod_icons_" + b + ".png");
      float inv = 1.0F / Ui.gs();
      g.pose().pushMatrix();
      g.pose().scale(inv, inv);
      int alpha = Math.round(255 * Ui.alpha);
      g.blit(RenderPipelines.GUI_TEXTURED, tex, Math.round(x * Ui.gs()), Math.round(y * Ui.gs()), (float)(i * b), 0.0F, phys, phys, b, b, UiAssets.MOD_ICON_IDS.length * b, b, alpha << 24 | 0xFFFFFF);
      g.pose().popMatrix();
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** DamageTint: the screen edges turn red as your health drops. */
public final class DamageTint extends Module {
   public final Setting.Slider start;
   public final Setting.Slider opacity;
   public final Setting.Color color;

   public DamageTint() {
      super("damagetint", "DamageTint", "Red screen edges when your health is low.", Category.VISUAL, "DamageTint", false);
      this.start = this.add(new Setting.Slider("start", "Start At", "Health where the tint begins.", 10, 100, 5, 50, "%"));
      this.opacity = this.add(new Setting.Slider("opacity", "Max Opacity", "", 10, 100, 5, 60, "%"));
      this.color = this.add(new Setting.Color("color", "Color", "", 0xFFFF0000));
   }

   public void render(final GuiGraphicsExtractor g, final Minecraft mc) {
      if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return;
      float max = mc.player.getMaxHealth();
      if (max <= 0) return;
      float f = mc.player.getHealth() / max;
      float s = (float)(this.start.get() / 100.0);
      if (f >= s) return;
      float strength = (1.0F - f / s) * (float)(this.opacity.get() / 100.0);
      int rgb = this.color.get() & 0xFFFFFF;
      int w = g.guiWidth();
      int h = g.guiHeight();
      int band = Math.max(8, Math.min(w, h) / 4);
      int steps = 16;
      for (int i = 0; i < steps; i++) {
         float t = 1.0F - (float)i / steps;
         int a = (int)(255 * strength * t * t / steps * 3);
         if (a <= 0) continue;
         if (a > 255) a = 255;
         int c = a << 24 | rgb;
         int o0 = band * i / steps;
         int o1 = band * (i + 1) / steps;
         g.fill(0, o0, w, o1, c);
         g.fill(0, h - o1, w, h - o0, c);
         g.fill(o0, o1, o1, h - o1, c);
         g.fill(w - o1, o1, w - o0, h - o1, c);
      }
   }
}

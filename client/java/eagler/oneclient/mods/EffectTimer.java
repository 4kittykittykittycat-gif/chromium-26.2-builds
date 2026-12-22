package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;

/** EffectTimerPlus + Status Effect Bars: duration and level on the HUD effect icons. */
public final class EffectTimer extends Module {
   public final Setting.Bool timer;
   public final Setting.Bool level;
   public final Setting.Bool bars;
   public final Setting.Color barColor;
   public final Setting.Color textColor;
   private final Map<Object, Integer> longest = new HashMap<>();

   public EffectTimer() {
      super("effecttimerplus", "Effect Timer Plus", "Time left, level and a duration bar on effect icons.", Category.HUD, "EffectTimerPlus", true);
      this.timer = this.add(new Setting.Bool("timer", "Show Time Left", "", true));
      this.level = this.add(new Setting.Bool("level", "Show Level", "", true));
      this.bars = this.add(new Setting.Bool("bars", "Duration Bars", "From Status Effect Bars.", true)).in("Bars");
      this.barColor = this.add(new Setting.Color("bar_color", "Bar Color", "", 0xFF55FF55)).in("Bars");
      this.textColor = this.add(new Setting.Color("text_color", "Text Color", "", 0xFFFFFFFF));
   }

   public void render(final GuiGraphicsExtractor g, final MobEffectInstance e, final int x, final int y) {
      Font font = Minecraft.getInstance().font;
      int col = this.textColor.get();
      if (this.level.get() && e.getAmplifier() > 0) {
         String lv = String.valueOf(e.getAmplifier() + 1);
         g.text(font, lv, x + 22 - font.width(lv), y + 2, col, true);
      }
      if (e.isInfiniteDuration()) return;
      int d = e.getDuration();
      if (this.timer.get()) {
         int s = d / 20;
         String t = s >= 3600 ? (s / 3600) + "h" : s >= 60 ? (s / 60) + ":" + String.format("%02d", s % 60) : s + "s";
         g.pose().pushMatrix();
         g.pose().translate(x + 12, y + 15);
         g.pose().scale(0.5F, 0.5F);
         g.text(font, t, -font.width(t) / 2, 0, col, true);
         g.pose().popMatrix();
      }
      if (this.bars.get()) {
         Object key = e.getEffect();
         int max = Math.max(d, this.longest.getOrDefault(key, d));
         this.longest.put(key, max);
         float f = max <= 0 ? 0 : d / (float)max;
         int w = Math.round(20 * f);
         g.fill(x + 2, y + 21, x + 22, y + 22, 0x80000000);
         g.fill(x + 2, y + 21, x + 2 + w, y + 22, this.barColor.get());
      }
   }

   @Override
   public void tick(final Minecraft mc) {
      if (mc.player == null) {
         this.longest.clear();
      } else if (!this.longest.isEmpty()) {
         this.longest.keySet().removeIf(k -> mc.player.getActiveEffects().stream().noneMatch(i -> i.getEffect() == k));
      }
   }
}

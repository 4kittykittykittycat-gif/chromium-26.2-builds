package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.HashMap;
import java.util.Map;

/** Smooth Scrolling: lists glide to their new position instead of jumping. */
public final class SmoothScrolling extends Module {
   private final Map<Object, double[]> state = new HashMap<>();
   public final Setting.Slider speed;

   public SmoothScrolling() {
      super("smoothscrolling", "Smooth Scrolling", "Smooth scrolling in lists and menus.", Category.QOL, "Smooth Scrolling Refurbished", true);
      this.speed = this.add(new Setting.Slider("speed", "Smoothness", "Higher is snappier.", 4, 40, 1, 14, ""));
   }

   public double value(final Object list, final double target) {
      long now = System.nanoTime();
      double[] s = this.state.get(list);
      if (s == null) {
         if (this.state.size() > 64) this.state.clear();
         this.state.put(list, new double[]{target, now});
         return target;
      }
      double dt = Math.min(0.1, (now - s[1]) / 1.0E9);
      s[1] = now;
      s[0] += (target - s[0]) * (1 - Math.exp(-this.speed.get() * dt));
      if (Math.abs(target - s[0]) < 0.25) s[0] = target;
      return s[0];
   }
}

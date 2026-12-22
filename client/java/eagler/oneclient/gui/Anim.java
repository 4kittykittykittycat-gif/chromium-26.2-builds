package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import java.util.HashMap;
import java.util.Map;

/** Frame-rate independent easing for hover fades, switches, page transitions. */
public final class Anim {
   private static final Map<String, double[]> STATE = new HashMap<>();

   private Anim() {
   }

   public static boolean enabled() {
      return OneClient.core == null || OneClient.core.animations.get();
   }

   /** Moves the value stored under {@code key} towards {@code target}; {@code rate} is per second. */
   public static float to(final String key, final float target, final float rate) {
      long now = System.nanoTime();
      double[] s = STATE.get(key);
      if (s == null || !enabled()) {
         if (s == null) {
            if (STATE.size() > 4096) STATE.clear();
            STATE.put(key, new double[]{target, now});
         } else {
            s[0] = target;
            s[1] = now;
         }
         return target;
      }
      double dt = Math.max(0.0, Math.min(0.1, (now - s[1]) / 1.0E9));
      s[1] = now;
      s[0] += (target - s[0]) * (1.0 - Math.exp(-rate * dt));
      if (Math.abs(target - s[0]) < 0.001) s[0] = target;
      return (float)s[0];
   }

   public static float hover(final String key, final boolean on) {
      return to(key, on ? 1.0F : 0.0F, 18.0F);
   }

   public static void reset(final String key, final float value) {
      STATE.put(key, new double[]{value, System.nanoTime()});
   }

   public static float easeOut(final float t) {
      float u = Math.max(0, Math.min(1, t));
      return 1.0F - (1.0F - u) * (1.0F - u) * (1.0F - u);
   }
}

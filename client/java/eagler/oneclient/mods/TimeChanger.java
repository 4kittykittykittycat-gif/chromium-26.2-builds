package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** PolyTime: set the time of day you see, without changing the world. */
public final class TimeChanger extends Module {
   public final Setting.Slider time;

   public TimeChanger() {
      super("polytime", "PolyTime", "Choose the time of day you see.", Category.VISUAL, "PolyTime", false);
      this.time = this.add(new Setting.Slider("time", "Time", "0 sunrise, 6000 noon, 12000 sunset, 18000 midnight.", 0, 23900, 100, 6000, ""));
   }

   public long override(final long ticks) {
      long day = Math.floorDiv(ticks, 24000L);
      return day * 24000L + (long)this.time.get();
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** WaveyCapes: capes sway in the wind and follow movement more smoothly. */
public final class WaveyCapes extends Module {
   public final Setting.Slider wind;
   public final Setting.Slider speed;
   public final Setting.Slider gravity;

   public WaveyCapes() {
      super("waveycapes", "WaveyCapes", "Capes that wave in the wind.", Category.VISUAL, "WaveyCapes", false);
      this.wind = this.add(new Setting.Slider("wind", "Wind Strength", "", 0, 20, 1, 6, ""));
      this.speed = this.add(new Setting.Slider("speed", "Wave Speed", "", 0.2, 4, 0.1, 1, "x"));
      this.gravity = this.add(new Setting.Slider("gravity", "Movement Response", "How far the cape lifts when you move.", 0.2, 2, 0.1, 1, "x"));
   }

   public void apply(final AvatarRenderState state) {
      double t = System.currentTimeMillis() / 1000.0 * this.speed.get();
      float w = (float)this.wind.get();
      state.capeLean = state.capeLean * (float)this.gravity.get() + (float)(Math.sin(t * 2.3) * 0.5 + 0.5) * w;
      state.capeLean2 = state.capeLean2 + (float)Math.sin(t * 1.7) * w * 0.6F;
      state.capeFlap = state.capeFlap + (float)Math.sin(t * 3.1) * w * 0.25F;
   }
}

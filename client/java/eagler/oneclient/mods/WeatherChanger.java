package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.WorldOverrides;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;

/** PolyWeather: choose the weather you see. */
public final class WeatherChanger extends Module {
   public final Setting.Choice weather;

   public WeatherChanger() {
      super("polyweather", "PolyWeather", "Choose the weather you see.", Category.VISUAL, "PolyWeather", false);
      this.weather = this.add(new Setting.Choice("weather", "Weather", "Rain turns to snow in cold biomes.", 0, "Clear", "Rain", "Thunder"));
   }

   @Override
   public void tick(final Minecraft mc) {
      int w = this.weather.get();
      WorldOverrides.rain = w == 0 ? 0.0F : 1.0F;
      WorldOverrides.thunder = w == 2 ? 1.0F : 0.0F;
   }

   @Override
   protected void onDisable() {
      WorldOverrides.rain = -1.0F;
      WorldOverrides.thunder = -1.0F;
   }
}

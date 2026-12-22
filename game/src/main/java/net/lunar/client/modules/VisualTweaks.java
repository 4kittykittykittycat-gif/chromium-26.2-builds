package net.lunar.client.modules;

import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;

/** Small render tweaks that each map onto one hook. */
public final class VisualTweaks {
	private VisualTweaks() {
	}

	/** Lunar's LIGHTING feature: fullbright by overriding the brightness option. */
	public static final class Fullbright extends Module {
		private final NumberSetting level = add(new NumberSetting("level", "Brightness", 10.0, 1.0, 15.0, 1.0));

		public Fullbright() {
			super("LIGHTING", "Fullbright", "See clearly in the dark without night vision.", ModuleCategory.VISUAL, false);
		}

		public float gamma(float vanilla) {
			return Math.max(vanilla, level.getFloat());
		}
	}

	public static final class HurtCam extends Module {
		private final NumberSetting strength = add(new NumberSetting("strength", "Shake Strength (%)", 0.0, 0.0, 100.0, 10.0));

		public HurtCam() {
			super("HURT_CAM", "Hurt Cam", "Change or remove the camera shake when you take damage.", ModuleCategory.PVP, true);
		}

		public float scale() {
			return strength.getFloat() / 100f;
		}
	}

	public static final class WeatherChanger extends Module {
		private final ModeSetting weather = add(new ModeSetting("weather", "Weather", "Clear", "Clear", "Rain"));

		public WeatherChanger() {
			super("WEATHER_CHANGER", "Weather Changer", "Choose the weather you see (client side only).", ModuleCategory.VISUAL, false);
		}

		public float rainLevel(float vanilla) {
			return weather.is("Clear") ? 0f : 1f;
		}
	}
}

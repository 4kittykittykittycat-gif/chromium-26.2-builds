package gg.dawn.eagler.modules;

import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;

/** Dawn's visual modules. */
public final class VisualModules {
	private VisualModules() {
	}

	// --------------------------------------------------------------- Brightness

	public static final class Brightness extends Module {
		public final Setting.Mode mode;
		public final Setting.Num level;

		public Brightness() {
			super("brightness", "Brightness", "Fullbright: see clearly in the dark", Category.VISUAL, false);
			this.mode = this.add(new Setting.Mode("mode", "Mode", 0, "Night Vision", "Gamma"));
			this.level = this.add(new Setting.Num("gamma", "Gamma", 10.0, 1.0, 15.0, 0.5));
		}

		public boolean nightVision() {
			return this.mode.get() == 0;
		}

		public float gamma(float vanilla) {
			return this.mode.get() == 1 ? this.level.asFloat() : vanilla;
		}
	}

	// --------------------------------------------------------------- Time Changer

	public static final class TimeChanger extends Module {
		public final Setting.Mode preset;
		public final Setting.Num time;

		public TimeChanger() {
			super("timechanger", "Time Changer", "Change the time of day on your screen only", Category.VISUAL, false);
			this.preset = this.add(new Setting.Mode("preset", "Preset", 0, "Custom", "Sunrise", "Day", "Noon", "Sunset", "Night", "Midnight"));
			this.time = this.add(new Setting.Num("time", "Custom Time", 6000, 0, 24000, 250));
		}

		public long time() {
			switch (this.preset.get()) {
				case 1:
					return 23000L;
				case 2:
					return 1000L;
				case 3:
					return 6000L;
				case 4:
					return 12000L;
				case 5:
					return 13000L;
				case 6:
					return 18000L;
				default:
					return (long)this.time.asInt();
			}
		}
	}

	// --------------------------------------------------------------- Weather Changer

	public static final class WeatherChanger extends Module {
		public final Setting.Mode weather;

		public WeatherChanger() {
			super("weatherchanger", "Weather Changer", "Change the weather on your screen only", Category.VISUAL, false);
			this.weather = this.add(new Setting.Mode("weather", "Weather", 0, "Clear", "Rain", "Thunder"));
		}

		public float rain(float vanilla) {
			return this.weather.get() == 0 ? 0F : 1F;
		}

		public float thunder(float vanilla) {
			return this.weather.get() == 2 ? 1F : 0F;
		}
	}

	// --------------------------------------------------------------- Toast Control

	public static final class ToastControl extends Module {
		public final Setting.Bool hideAll;
		public final Setting.Bool hideAdvancements;
		public final Setting.Bool hideRecipes;
		public final Setting.Bool hideTutorials;
		public final Setting.Bool hideSystem;
		public final Setting.Bool hideMusic;

		public ToastControl() {
			super("toastcontrol", "Toast Control", "Hide the pop-up notifications you don't want", Category.VISUAL, false);
			this.hideAll = this.add(new Setting.Bool("hideAll", "Hide All Toasts", false));
			this.hideAdvancements = this.add(new Setting.Bool("hideAdvancements", "Hide Advancements", true));
			this.hideRecipes = this.add(new Setting.Bool("hideRecipes", "Hide Recipes", true));
			this.hideTutorials = this.add(new Setting.Bool("hideTutorials", "Hide Tutorials", true));
			this.hideSystem = this.add(new Setting.Bool("hideSystem", "Hide System Messages", false));
			this.hideMusic = this.add(new Setting.Bool("hideMusic", "Hide Now Playing", false));
		}

		public boolean allow(Toast toast) {
			if (this.hideAll.on()) {
				return false;
			}
			if (toast instanceof AdvancementToast) {
				return !this.hideAdvancements.on();
			}
			if (toast instanceof RecipeToast) {
				return !this.hideRecipes.on();
			}
			if (toast instanceof TutorialToast) {
				return !this.hideTutorials.on();
			}
			if (toast instanceof SystemToast) {
				return !this.hideSystem.on();
			}
			if (toast instanceof NowPlayingToast) {
				return !this.hideMusic.on();
			}
			return true;
		}
	}
}

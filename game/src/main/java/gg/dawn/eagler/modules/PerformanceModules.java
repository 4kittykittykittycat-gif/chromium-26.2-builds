package gg.dawn.eagler.modules;

import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.client.particle.Particle;

/** Dawn's performance options that make sense in a browser. */
public final class PerformanceModules {
	private PerformanceModules() {
	}

	// --------------------------------------------------------------- Performance

	public static final class Performance extends Module {
		public final Setting.Bool limitUnfocused;
		public final Setting.Num unfocusedFps;
		public final Setting.Bool limitMenus;
		public final Setting.Num menuFps;

		public Performance() {
			super("performance", "Performance", "Save power and FPS when you aren't playing", Category.PERFORMANCE, true);
			this.limitUnfocused = this.add(new Setting.Bool("limitUnfocused", "Limit FPS When Unfocused", true));
			this.unfocusedFps = this.add(new Setting.Num("unfocusedFps", "Unfocused FPS", 15, 1, 60, 1));
			this.limitMenus = this.add(new Setting.Bool("limitMenus", "Limit FPS In Menus", false));
			this.menuFps = this.add(new Setting.Num("menuFps", "Menu FPS", 60, 15, 240, 5));
		}

		public int framerateLimit(int limit) {
			int out = limit;
			try {
				if (this.limitUnfocused.on() && !this.mc.getWindow().isFocused()) {
					out = Math.min(out, this.unfocusedFps.asInt());
				}
			} catch (RuntimeException ignored) {
			}
			if (this.limitMenus.on() && this.mc.level == null) {
				out = Math.min(out, this.menuFps.asInt());
			}
			return Math.max(1, out);
		}
	}

	// --------------------------------------------------------------- Particles

	public static final class Particles extends Module {
		public final Setting.Bool hideAll;
		public final Setting.Num amount;
		private long seed = 0x2545F4914F6CDD1DL;

		public Particles() {
			super("particles", "Particles", "Show fewer particles for more FPS", Category.PERFORMANCE, false);
			this.hideAll = this.add(new Setting.Bool("hideAll", "Hide All Particles", false));
			this.amount = this.add(new Setting.Num("amount", "Particle Amount", 50, 0, 100, 5, "%"));
		}

		private double nextDouble() {
			this.seed ^= this.seed << 13;
			this.seed ^= this.seed >>> 7;
			this.seed ^= this.seed << 17;
			return (this.seed >>> 11) * 0x1.0p-53;
		}

		public boolean allow(Particle particle) {
			if (this.hideAll.on()) {
				return false;
			}
			double keep = this.amount.get() / 100.0;
			return keep >= 1.0 || this.nextDouble() < keep;
		}
	}
}

package net.lunar.client.modules.hud;

import net.lunar.client.Lunar;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.player.LocalPlayer;

/** One-line text HUD features from Lunar's list. Each is tiny, so they share a file. */
public final class InfoHudModules {
	private InfoHudModules() {
	}

	public static final class Combo extends TextHudModule {
		public Combo() {
			super("COMBO", "Combo", "Counts consecutive hits on a target before you get hit.", false, 0.005f, 0.60f);
		}

		@Override
		protected String text() {
			int c = Lunar.combat().combo();
			return c == 0 ? "No Combo" : c + " Combo";
		}

		@Override
		protected String sampleText() {
			return "3 Combo";
		}
	}

	public static final class Reach extends TextHudModule {
		public Reach() {
			super("REACH_DISPLAY", "Reach Display", "Shows how far away your last hit landed.", false, 0.005f, 0.65f);
		}

		@Override
		protected String text() {
			double r = Lunar.combat().recentReach();
			if (r < 0) {
				return "Hasn't attacked";
			}
			return (Math.round(r * 100.0) / 100.0) + " blocks";
		}

		@Override
		protected String sampleText() {
			return "2.87 blocks";
		}
	}

	public static final class ToggleSneak extends TextHudModule {
		public ToggleSneak() {
			super("TOGGLE_SNEAK", "Toggle Sneak", "Shows your sprint and sneak state (uses the game's toggle options).", true, 0.005f, 0.135f);
		}

		@Override
		protected String text() {
			LocalPlayer p = mc.player;
			if (p == null) {
				return "";
			}
			var o = mc.options;
			if (p.getAbilities().flying) {
				return "Flying";
			}
			if (o.toggleCrouch().get() && o.keyShift.isDown()) {
				return "Sneaking (Toggled)";
			}
			if (p.isShiftKeyDown()) {
				return "Sneaking (Key Held)";
			}
			if (o.toggleSprint().get() && o.keySprint.isDown()) {
				return "Sprinting (Toggled)";
			}
			if (p.isSprinting()) {
				return "Sprinting (Vanilla)";
			}
			return "";
		}

		@Override
		protected String sampleText() {
			return "Sprinting (Toggled)";
		}
	}

	public static final class Saturation extends TextHudModule {
		public Saturation() {
			super("SATURATION", "Saturation", "Shows your hidden food saturation.", false, 0.005f, 0.70f);
		}

		@Override
		protected String text() {
			if (mc.player == null) {
				return "Saturation: 5.0";
			}
			float s = mc.player.getFoodData().getSaturationLevel();
			return "Saturation: " + (Math.round(s * 10f) / 10f);
		}
	}

	public static final class Speed extends TextHudModule {
		private final BooleanSetting vertical = add(new BooleanSetting("vertical", "Include Vertical", false));
		private double lastX;
		private double lastY;
		private double lastZ;
		private boolean hasLast;
		private double speed;

		public Speed() {
			super("MOMENTUM", "Speed", "Shows how fast you are moving in blocks per second.", false, 0.005f, 0.75f);
		}

		@Override
		public void onTick() {
			LocalPlayer p = mc.player;
			if (p == null) {
				hasLast = false;
				return;
			}
			if (hasLast) {
				double dx = p.getX() - lastX;
				double dy = vertical.get() ? p.getY() - lastY : 0;
				double dz = p.getZ() - lastZ;
				speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
			}
			lastX = p.getX();
			lastY = p.getY();
			lastZ = p.getZ();
			hasLast = true;
		}

		@Override
		protected String text() {
			return (Math.round(speed * 100.0) / 100.0) + " m/s";
		}
	}

	public static final class DayCounter extends TextHudModule {
		public DayCounter() {
			super("DAY_COUNTER", "Day Counter", "Shows the current in-game day.", false, 0.005f, 0.80f);
		}

		@Override
		protected String text() {
			if (mc.level == null) {
				return "Day 1";
			}
			return "Day " + (mc.level.getOverworldClockTime() / 24000L + 1);
		}
	}

	public static final class Playtime extends TextHudModule {
		private long sessionStart;

		public Playtime() {
			super("PLAYTIME", "Playtime", "Shows how long you have been in this world or server.", false, 0.005f, 0.85f);
		}

		@Override
		public void onTick() {
			if (mc.player == null) {
				sessionStart = 0;
			} else if (sessionStart == 0) {
				sessionStart = System.currentTimeMillis();
			}
		}

		@Override
		protected String text() {
			long ms = sessionStart == 0 ? 0 : System.currentTimeMillis() - sessionStart;
			return formatHms(ms / 1000L);
		}
	}

	public static final class Stopwatch extends TextHudModule {
		private boolean running;
		private long startedAt;
		private long accumulated;

		public Stopwatch() {
			super("STOPWATCH", "Stopwatch", "Bind a key in Controls to start and stop it; turn the mod off and on to reset.", false, 0.005f, 0.90f);
		}

		@Override
		protected void onEnable() {
			running = false;
			accumulated = 0;
		}

		@Override
		public void onTick() {
			while (Lunar.keys().stopwatch.consumeClick()) {
				long now = System.currentTimeMillis();
				if (running) {
					accumulated += now - startedAt;
				} else {
					startedAt = now;
				}
				running = !running;
			}
		}

		@Override
		protected String text() {
			long ms = accumulated + (running ? System.currentTimeMillis() - startedAt : 0);
			long tenths = (ms / 100L) % 10L;
			return formatHms(ms / 1000L) + "." + tenths;
		}
	}

	static String formatHms(long totalSeconds) {
		long h = totalSeconds / 3600;
		long m = (totalSeconds / 60) % 60;
		long s = totalSeconds % 60;
		String mm = m < 10 ? "0" + m : Long.toString(m);
		String ss = s < 10 ? "0" + s : Long.toString(s);
		return h > 0 ? h + ":" + mm + ":" + ss : m + ":" + ss;
	}
}

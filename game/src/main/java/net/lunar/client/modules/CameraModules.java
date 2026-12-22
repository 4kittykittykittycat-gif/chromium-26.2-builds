package net.lunar.client.modules;

import net.lunar.client.Lunar;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Camera and screen-effect features that need no extra hooks. */
public final class CameraModules {
	private CameraModules() {
	}

	/** Lunar's SNAPLOOK: hold a key to look at yourself from the front. */
	public static final class Snaplook extends Module {
		private boolean active;
		private CameraType previous;

		public Snaplook() {
			super("SNAPLOOK", "Snaplook", "Hold the Snaplook key to see yourself from the front.", ModuleCategory.VISUAL, true);
		}

		@Override
		public void onTick() {
			boolean held = mc.player != null && mc.gui.screen() == null && Lunar.keys().snaplook.isDown();
			if (held && !active) {
				active = true;
				previous = mc.options.getCameraType();
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			} else if (!held && active) {
				active = false;
				if (previous != null) {
					mc.options.setCameraType(previous);
				}
			}
		}
	}

	/** Lunar's FOV: a fixed field of view that ignores sprinting and speed effects. */
	public static final class Fov extends Module {
		private final BooleanSetting staticFov = add(new BooleanSetting("static", "Static FOV (no sprint/speed change)", true));

		public Fov() {
			super("FOV", "FOV", "Keep your field of view steady while sprinting or under speed effects.", ModuleCategory.VISUAL, false);
		}

		public float apply(float computed) {
			if (!staticFov.get()) {
				return computed;
			}
			return mc.options.fov().get().intValue();
		}
	}

	/** Lunar's DAMAGE_TINT: red screen edges when your health is low. */
	public static final class DamageTint extends Module {
		private final NumberSetting below = add(new NumberSetting("below", "Show Below (hearts)", 5, 1, 10, 1));
		private final NumberSetting strength = add(new NumberSetting("strength", "Strength (%)", 60, 10, 100, 10));

		public DamageTint() {
			super("DAMAGE_TINT", "Damage Tint", "Tints the screen edges red when your health is low.", ModuleCategory.VISUAL, false);
		}

		public void render(GuiGraphicsExtractor g) {
			if (mc.player == null) {
				return;
			}
			float hearts = mc.player.getHealth() / 2f;
			if (hearts >= below.get()) {
				return;
			}
			float t = 1f - hearts / below.getFloat();
			int alpha = (int) (t * strength.get() / 100.0 * 200);
			int w = g.guiWidth();
			int h = g.guiHeight();
			int band = Math.max(8, Math.min(w, h) / 6);
			for (int i = 0; i < band; i++) {
				int a = alpha * (band - i) / band;
				int c = (a << 24) | 0xB00000;
				g.fill(0, i, w, i + 1, c);
				g.fill(0, h - i - 1, w, h - i, c);
				g.fill(i, band, i + 1, h - band, c);
				g.fill(w - i - 1, band, w - i, h - band, c);
			}
		}
	}
}

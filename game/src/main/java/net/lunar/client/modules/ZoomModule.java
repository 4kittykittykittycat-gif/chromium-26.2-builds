package net.lunar.client.modules;

import net.lunar.client.Lunar;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;

/** Hold the zoom key (default C) to zoom; scroll while zooming to change the level. */
public final class ZoomModule extends Module {
	private final NumberSetting factor = add(new NumberSetting("factor", "Zoom Factor", 4.0, 1.5, 16.0, 0.5));
	private final BooleanSetting smooth = add(new BooleanSetting("smooth", "Smooth Zoom", true));
	private final BooleanSetting scroll = add(new BooleanSetting("scroll", "Scroll To Adjust", true));
	private final BooleanSetting lowerSensitivity = add(new BooleanSetting("sensitivity", "Lower Sensitivity", true));

	private float scrollMultiplier = 1f;
	private float current = 1f;
	private float previous = 1f;

	public ZoomModule() {
		super("ZOOM", "Zoom", "Allows you to smoothly zoom in and out.", ModuleCategory.VISUAL, true);
	}

	private boolean held() {
		return isEnabled() && mc.gui.screen() == null && Lunar.keys().zoom.isDown();
	}

	private float target() {
		return held() ? Math.max(1f, factor.getFloat() * scrollMultiplier) : 1f;
	}

	@Override
	public void onTick() {
		if (!held()) {
			scrollMultiplier = 1f;
		}
		previous = current;
		float t = target();
		current = smooth.get() ? current + (t - current) * 0.5f : t;
		if (Math.abs(current - t) < 0.01f) {
			current = t;
		}
	}

	@Override
	protected void onDisable() {
		current = previous = scrollMultiplier = 1f;
	}

	public float modifyFov(float fov, float partialTicks) {
		float z = previous + (current - previous) * partialTicks;
		return z <= 1.0001f ? fov : fov / z;
	}

	/** @return true if the scroll was used for zoom and must not change the hotbar slot. */
	public boolean onScroll(double dy) {
		if (!held() || !scroll.get() || dy == 0) {
			return false;
		}
		scrollMultiplier *= dy > 0 ? 1.25f : 0.8f;
		float max = 64f / factor.getFloat();
		float min = 1f / factor.getFloat();
		scrollMultiplier = Math.max(min, Math.min(max, scrollMultiplier));
		return true;
	}

	public double sensitivityScale() {
		if (!lowerSensitivity.get() || current <= 1.0001f) {
			return 1.0;
		}
		return 1.0 / current;
	}
}

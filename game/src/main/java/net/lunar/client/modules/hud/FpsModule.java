package net.lunar.client.modules.hud;

import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;

public final class FpsModule extends TextHudModule {
	private final BooleanSetting reverse = add(new BooleanSetting("reverse", "Label First", false));

	public FpsModule() {
		super("FPS", "FPS", "Display your FPS on the HUD.", true, 0.005f, 0.01f);
	}

	@Override
	protected String text() {
		int fps = mc.getFps();
		return reverse.get() ? "FPS: " + fps : fps + " FPS";
	}
}

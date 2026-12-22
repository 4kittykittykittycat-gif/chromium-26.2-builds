package net.lunar.client.modules.hud;

import net.lunar.client.Lunar;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;

public final class CpsModule extends TextHudModule {
	private final BooleanSetting showRight = add(new BooleanSetting("showRight", "Show Right Click", false));

	public CpsModule() {
		super("CPS", "CPS", "Displays your clicking speed on the HUD.", true, 0.005f, 0.06f);
	}

	@Override
	protected String text() {
		int left = Lunar.clicks().leftCps();
		if (showRight.get()) {
			return left + " | " + Lunar.clicks().rightCps() + " CPS";
		}
		return left + " CPS";
	}
}

package net.lunar.client.modules.hud;

import java.util.Date;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;

public final class ClockModule extends TextHudModule {
	private final BooleanSetting twentyFour = add(new BooleanSetting("24h", "24 Hour", false));
	private final BooleanSetting seconds = add(new BooleanSetting("seconds", "Show Seconds", false));

	public ClockModule() {
		super("CLOCK", "Clock", "Displays your local time.", false, 0.005f, 0.16f);
	}

	@Override
	@SuppressWarnings("deprecation") // java.util.Date is the TeaVM-friendly local time source
	protected String text() {
		Date now = new Date();
		int h = now.getHours();
		int m = now.getMinutes();
		String suffix = "";
		if (!twentyFour.get()) {
			suffix = h >= 12 ? " PM" : " AM";
			h = h % 12;
			if (h == 0) {
				h = 12;
			}
		}
		String out = h + ":" + pad(m);
		if (seconds.get()) {
			out += ":" + pad(now.getSeconds());
		}
		return out + suffix;
	}

	private static String pad(int v) {
		return v < 10 ? "0" + v : Integer.toString(v);
	}
}

package net.lunar.client.modules.hud;

import java.util.ArrayList;
import java.util.List;
import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;

public final class PotionEffectsModule extends HudModule {
	private static final int ROW = 20;
	private static final int PAD = 4;

	private final BooleanSetting background = add(backgroundSetting());
	private final BooleanSetting colorNames = add(new BooleanSetting("color", "Effect Color Names", true));
	private final BooleanSetting blink = add(new BooleanSetting("blink", "Blink Under 10s", true));
	private final BooleanSetting hideVanilla = add(new BooleanSetting("hideVanilla", "Hide Vanilla Effect Icons", true));

	public boolean hidesVanilla() {
		return isEnabled() && hideVanilla.get();
	}

	public PotionEffectsModule() {
		super("POTION_EFFECTS", "Potion Effects", "Lists your active effects with their level and time left.", true, 0.85f, 0.25f);
	}

	private record Line(String name, String time, int color, boolean ending) {
	}

	private List<Line> lines(boolean editing) {
		List<Line> out = new ArrayList<>();
		if (mc.player != null) {
			for (MobEffectInstance e : mc.player.getActiveEffects()) {
				if (!e.isVisible()) {
					continue;
				}
				String name = e.getEffect().value().getDisplayName().getString();
				if (e.getAmplifier() > 0) {
					name += " " + roman(e.getAmplifier() + 1);
				}
				String time = e.isInfiniteDuration() ? "**:**" : ticks(e.getDuration());
				out.add(new Line(name, time, 0xFF000000 | e.getEffect().value().getColor(), !e.isInfiniteDuration() && e.endsWithin(200)));
			}
		}
		if (out.isEmpty() && editing) {
			out.add(new Line("Speed II", "1:30", 0xFF33EBFF, false));
			out.add(new Line("Strength", "0:08", 0xFFFFC700, true));
		}
		return out;
	}

	private static String ticks(int t) {
		int s = t / 20;
		int m = s / 60;
		s %= 60;
		return m + ":" + (s < 10 ? "0" + s : Integer.toString(s));
	}

	private static String roman(int n) {
		String[] r = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return n >= 1 && n <= 10 ? r[n - 1] : Integer.toString(n);
	}

	@Override
	public int width() {
		int w = 80;
		for (Line l : lines(true)) {
			w = Math.max(w, Math.max(mc.font.width(l.name()), mc.font.width(l.time())) + PAD * 2);
		}
		return w;
	}

	@Override
	public int height() {
		return Math.max(1, lines(true).size()) * ROW + PAD;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		List<Line> ls = lines(editing);
		if (ls.isEmpty()) {
			return;
		}
		int w = width();
		if (background.get()) {
			g.fill(0, 0, w, ls.size() * ROW + PAD, 0x6F000000);
		}
		boolean blinkOff = blink.get() && (System.currentTimeMillis() / 500L) % 2L == 0L;
		int y = PAD;
		for (Line l : ls) {
			g.text(mc.font, l.name(), PAD, y, colorNames.get() ? l.color() : 0xFFFFFFFF, true);
			if (!(l.ending() && blinkOff)) {
				g.text(mc.font, l.time(), PAD, y + 9, 0xFFAAAAAA, true);
			}
			y += ROW;
		}
	}
}

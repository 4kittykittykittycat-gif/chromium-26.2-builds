package net.lunar.client.module;

import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A HUD element that shows one line of text in a fixed-size box, like most Lunar info mods. */
public abstract class TextHudModule extends HudModule {
	private static final int MIN_WIDTH = 56;
	private static final int PAD_X = 5;
	private static final int HEIGHT = 18;

	protected final BooleanSetting background = add(backgroundSetting());
	protected final BooleanSetting brackets = add(new BooleanSetting("brackets", "Brackets", false));
	protected final BooleanSetting shadow = add(new BooleanSetting("shadow", "Text Shadow", true));
	protected final ColorSetting textColor = add(new ColorSetting("textColor", "Text Color", 0xFFFFFFFF));

	protected TextHudModule(String id, String name, String description, boolean enabledByDefault, float relX, float relY) {
		super(id, name, description, enabledByDefault, relX, relY);
	}

	/** Text for live gameplay. */
	protected abstract String text();

	/** Text shown in the HUD editor when there is no live value (e.g. not in a world). */
	protected String sampleText() {
		return text();
	}

	private String displayed(boolean editing) {
		String t = editing ? sampleText() : text();
		if (t == null) {
			t = "";
		}
		return brackets.get() ? "[" + t + "]" : t;
	}

	@Override
	public int width() {
		return Math.max(MIN_WIDTH, mc.font.width(displayed(true)) + PAD_X * 2);
	}

	@Override
	public int height() {
		return HEIGHT;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		String t = displayed(editing);
		if (!editing && (t.isEmpty() || "[]".equals(t))) {
			return;
		}
		int w = width();
		if (background.get()) {
			g.fill(0, 0, w, HEIGHT, 0x6F000000);
		}
		int tx = (w - mc.font.width(t)) / 2;
		int ty = (HEIGHT - mc.font.lineHeight) / 2 + 1;
		g.text(mc.font, t, tx, ty, textColor.get(), shadow.get());
	}
}

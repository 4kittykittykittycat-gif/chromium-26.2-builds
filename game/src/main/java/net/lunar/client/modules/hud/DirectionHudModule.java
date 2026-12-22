package net.lunar.client.modules.hud;

import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Compass strip across the top of the screen. */
public final class DirectionHudModule extends HudModule {
	private static final int WIDTH = 160;
	private static final int HEIGHT = 16;
	private static final float VISIBLE_DEGREES = 120f;
	private static final String[] LABELS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	private final BooleanSetting background = add(backgroundSetting());
	private final BooleanSetting showDegrees = add(new BooleanSetting("degrees", "Show Degrees", true));

	public DirectionHudModule() {
		super("DIRECTION_HUD", "Direction HUD", "A compass bar showing which way you face.", false, 0.40f, 0.005f);
	}

	@Override
	public int width() {
		return WIDTH;
	}

	@Override
	public int height() {
		return showDegrees.get() ? HEIGHT + 10 : HEIGHT;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		float yaw = mc.player == null ? 180f : mc.player.getViewYRot(partialTicks);
		yaw = ((yaw % 360f) + 360f) % 360f;
		if (background.get()) {
			g.fill(0, 0, WIDTH, HEIGHT, 0x6F000000);
		}
		float pxPerDeg = WIDTH / VISIBLE_DEGREES;
		for (int i = 0; i < 24; i++) {
			float angle = i * 15f;
			float delta = angle - yaw;
			if (delta > 180f) {
				delta -= 360f;
			} else if (delta < -180f) {
				delta += 360f;
			}
			if (Math.abs(delta) > VISIBLE_DEGREES / 2f) {
				continue;
			}
			int x = Math.round(WIDTH / 2f + delta * pxPerDeg);
			if (i % 3 == 0) {
				String label = LABELS[(i / 3) % 8];
				int color = label.length() == 1 ? 0xFFFFFFFF : 0xFFAAAAAA;
				g.text(mc.font, label, x - mc.font.width(label) / 2, 4, color, true);
			} else {
				g.fill(x, 6, x + 1, 10, 0x80FFFFFF);
			}
		}
		g.fill(WIDTH / 2, 0, WIDTH / 2 + 1, 3, 0xFFF7A35C);
		if (showDegrees.get()) {
			String deg = Integer.toString(Math.round(yaw) % 360);
			g.text(mc.font, deg, (WIDTH - mc.font.width(deg)) / 2, HEIGHT + 1, 0xFFDDDDDD, true);
		}
	}
}

package net.lunar.client.modules.hud;

import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class KeystrokesModule extends HudModule {
	private static final int KEY = 22;
	private static final int GAP = 2;
	private static final int WIDTH = KEY * 3 + GAP * 2;

	private final BooleanSetting showMouse = add(new BooleanSetting("mouse", "Show Mouse Buttons", true));
	private final BooleanSetting showCps = add(new BooleanSetting("cps", "Show CPS On Buttons", true));
	private final BooleanSetting showSpace = add(new BooleanSetting("space", "Show Space Bar", true));
	private final ColorSetting pressedColor = add(new ColorSetting("pressedColor", "Pressed Color", 0xFFFFFFFF));
	private final ColorSetting textColor = add(new ColorSetting("textColor", "Text Color", 0xFFFFFFFF));

	/** 0..1 fade per key so presses animate like Lunar's instead of snapping. */
	private final float[] fade = new float[7];
	private long lastFrame;

	public KeystrokesModule() {
		super("KEYSTROKES", "Key Strokes", "Displays when your movement, mouse or space bar is pressed.", true, 0.005f, 0.52f);
	}

	@Override
	public int width() {
		return WIDTH;
	}

	@Override
	public int height() {
		int h = KEY * 2 + GAP;
		if (showMouse.get()) {
			h += GAP + KEY;
		}
		if (showSpace.get()) {
			h += GAP + 10;
		}
		return h;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
		lastFrame = now;

		var o = mc.options;
		key(g, 0, KEY + GAP, 0, KEY, KEY, label(o.keyUp, "W"), o.keyUp.isDown(), null, dt);
		key(g, 1, 0, KEY + GAP, KEY, KEY, label(o.keyLeft, "A"), o.keyLeft.isDown(), null, dt);
		key(g, 2, KEY + GAP, KEY + GAP, KEY, KEY, label(o.keyDown, "S"), o.keyDown.isDown(), null, dt);
		key(g, 3, (KEY + GAP) * 2, KEY + GAP, KEY, KEY, label(o.keyRight, "D"), o.keyRight.isDown(), null, dt);

		int y = (KEY + GAP) * 2;
		if (showMouse.get()) {
			int half = (WIDTH - GAP) / 2;
			String lc = showCps.get() ? Lunar.clicks().leftCps() + " CPS" : null;
			String rc = showCps.get() ? Lunar.clicks().rightCps() + " CPS" : null;
			key(g, 4, 0, y, half, KEY, "LMB", o.keyAttack.isDown(), lc, dt);
			key(g, 5, half + GAP, y, WIDTH - half - GAP, KEY, "RMB", o.keyUse.isDown(), rc, dt);
			y += KEY + GAP;
		}
		if (showSpace.get()) {
			boolean down = o.keyJump.isDown();
			advance(6, down, dt);
			g.fill(0, y, WIDTH, y + 10, blend(6));
			int bar = 0xFF000000 | (down ? 0x000000 : textColor.get() & 0xFFFFFF);
			g.fill(WIDTH / 2 - 12, y + 4, WIDTH / 2 + 12, y + 6, bar);
		}
	}

	private static String label(KeyMapping mapping, String fallback) {
		String s = mapping.getTranslatedKeyMessage().getString();
		if (s == null || s.isEmpty()) {
			return fallback;
		}
		return s.length() > 3 ? s.substring(0, 3) : s;
	}

	private void advance(int i, boolean down, float dt) {
		float speed = dt * 10f;
		fade[i] = down ? Math.min(1f, fade[i] + speed) : Math.max(0f, fade[i] - speed);
	}

	private int blend(int i) {
		float t = fade[i];
		int p = pressedColor.get();
		int a = (int) (0x6F + (0xB0 - 0x6F) * t);
		int r = (int) (((p >> 16) & 0xFF) * t);
		int gC = (int) (((p >> 8) & 0xFF) * t);
		int b = (int) ((p & 0xFF) * t);
		return (a << 24) | (r << 16) | (gC << 8) | b;
	}

	private void key(GuiGraphicsExtractor g, int i, int x, int y, int w, int h, String text, boolean down, String sub, float dt) {
		advance(i, down, dt);
		g.fill(x, y, x + w, y + h, blend(i));
		int color = fade[i] > 0.5f ? 0xFF000000 : textColor.get();
		if (sub == null) {
			int tx = x + (w - mc.font.width(text)) / 2;
			g.text(mc.font, text, tx, y + (h - mc.font.lineHeight) / 2 + 1, color, false);
		} else {
			int tx = x + (w - mc.font.width(text)) / 2;
			g.text(mc.font, text, tx, y + 3, color, false);
			g.pose().pushMatrix();
			g.pose().translate(x + w / 2f, y + 14);
			g.pose().scale(0.6f, 0.6f);
			g.text(mc.font, sub, -mc.font.width(sub) / 2, 0, color, false);
			g.pose().popMatrix();
		}
	}
}

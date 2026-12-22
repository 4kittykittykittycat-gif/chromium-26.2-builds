package net.lunar.client.setting;

import org.json.JSONObject;

/** ARGB colour. The mod menu cycles through a preset palette; a picker screen can come later. */
public final class ColorSetting extends Setting {
	private static final int[] PALETTE = {
		0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000,
		0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55,
		0xFF55FFFF, 0xFF5555FF, 0xFFFF55FF, 0xFFF7A35C
	};
	private static final String[] NAMES = {
		"White", "Gray", "Dark Gray", "Black",
		"Red", "Gold", "Yellow", "Green",
		"Aqua", "Blue", "Pink", "Lunar"
	};

	private int argb;

	public ColorSetting(String id, String name, int defaultArgb) {
		super(id, name);
		this.argb = defaultArgb;
	}

	public int get() {
		return argb;
	}

	/** Same colour with a replaced alpha channel (0-255). */
	public int withAlpha(int alpha) {
		return (argb & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
	}

	public void set(int argb) {
		this.argb = argb;
	}

	private int paletteIndex() {
		for (int i = 0; i < PALETTE.length; i++) {
			if (PALETTE[i] == argb) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public String displayValue() {
		int i = paletteIndex();
		return i >= 0 ? NAMES[i] : "#" + Integer.toHexString(argb & 0xFFFFFF);
	}

	@Override
	public void cycle(boolean backwards) {
		int i = paletteIndex();
		int n = PALETTE.length;
		i = i < 0 ? 0 : (i + (backwards ? n - 1 : 1)) % n;
		argb = PALETTE[i];
	}

	@Override
	public void write(JSONObject out) {
		out.put(id(), argb);
	}

	@Override
	public void read(JSONObject in) {
		if (in.has(id())) {
			argb = in.optInt(id(), argb);
		}
	}
}

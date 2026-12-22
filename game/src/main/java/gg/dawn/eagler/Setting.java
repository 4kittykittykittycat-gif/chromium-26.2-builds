package gg.dawn.eagler;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * A single module option. Mirrors the setting kinds Dawn's modules declare
 * (toggles, sliders, colours, choices and keybinds) without Dawn's
 * annotation/reflection machinery, which TeaVM cannot run.
 */
public abstract class Setting<T> {
	public final String id;
	public final String name;
	protected T value;
	protected final T defaultValue;

	protected Setting(String id, String name, T defaultValue) {
		this.id = id;
		this.name = name;
		this.value = defaultValue;
		this.defaultValue = defaultValue;
	}

	public T get() {
		return this.value;
	}

	public void set(T value) {
		this.value = value;
	}

	public void reset() {
		this.value = this.defaultValue;
	}

	public abstract String display();

	public abstract JsonElement save();

	public abstract void load(JsonElement element);

	public static final class Bool extends Setting<Boolean> {
		public Bool(String id, String name, boolean def) {
			super(id, name, def);
		}

		public boolean on() {
			return this.value;
		}

		public void toggle() {
			this.value = !this.value;
		}

		@Override
		public String display() {
			return this.value ? "ON" : "OFF";
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement element) {
			if (element.isJsonPrimitive()) {
				this.value = element.getAsBoolean();
			}
		}
	}

	public static final class Num extends Setting<Double> {
		public final double min;
		public final double max;
		public final double step;
		public final String suffix;

		public Num(String id, String name, double def, double min, double max, double step, String suffix) {
			super(id, name, def);
			this.min = min;
			this.max = max;
			this.step = step;
			this.suffix = suffix;
		}

		public Num(String id, String name, double def, double min, double max, double step) {
			this(id, name, def, min, max, step, "");
		}

		public int asInt() {
			return (int)Math.round(this.value);
		}

		public float asFloat() {
			return this.value.floatValue();
		}

		@Override
		public void set(Double v) {
			double clamped = Math.max(this.min, Math.min(this.max, v));
			if (this.step > 0.0) {
				clamped = Math.round((clamped - this.min) / this.step) * this.step + this.min;
			}
			this.value = Math.max(this.min, Math.min(this.max, clamped));
		}

		public double fraction() {
			return this.max <= this.min ? 0.0 : (this.value - this.min) / (this.max - this.min);
		}

		public void setFraction(double f) {
			this.set(this.min + Math.max(0.0, Math.min(1.0, f)) * (this.max - this.min));
		}

		@Override
		public String display() {
			if (this.step >= 1.0) {
				return this.asInt() + this.suffix;
			}
			double r = Math.round(this.value * 100.0) / 100.0;
			return r + this.suffix;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement element) {
			if (element.isJsonPrimitive()) {
				this.set(element.getAsDouble());
			}
		}
	}

	public static final class Mode extends Setting<Integer> {
		public final String[] modes;

		public Mode(String id, String name, int def, String... modes) {
			super(id, name, def);
			this.modes = modes;
		}

		public String mode() {
			return this.modes[Math.max(0, Math.min(this.modes.length - 1, this.value))];
		}

		public boolean is(String mode) {
			return this.mode().equals(mode);
		}

		public void cycle(int dir) {
			int n = this.modes.length;
			this.value = ((this.value + dir) % n + n) % n;
		}

		@Override
		public String display() {
			return this.mode();
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.mode());
		}

		@Override
		public void load(JsonElement element) {
			if (element.isJsonPrimitive()) {
				String s = element.getAsString();
				for (int i = 0; i < this.modes.length; i++) {
					if (this.modes[i].equals(s)) {
						this.value = i;
						return;
					}
				}
			}
		}
	}

	/** ARGB colour, edited through a fixed palette plus an alpha step. */
	public static final class Color extends Setting<Integer> {
		public static final int[] PALETTE = {
			0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000, 0xFFFF5555, 0xFFFFAA00,
			0xFFFFFF55, 0xFF55FF55, 0xFF55FFFF, 0xFF5599FF, 0xFFAA55FF, 0xFFFF55FF,
			0xFFFF8A3D, 0xFF7C5CFF
		};

		public Color(String id, String name, int argb) {
			super(id, name, argb);
		}

		public int argb() {
			return this.value;
		}

		public void cycle(int dir) {
			int rgb = this.value | 0xFF000000;
			int idx = 0;
			for (int i = 0; i < PALETTE.length; i++) {
				if (PALETTE[i] == rgb) {
					idx = i;
					break;
				}
			}
			int n = PALETTE.length;
			int next = PALETTE[((idx + dir) % n + n) % n];
			this.value = (this.value & 0xFF000000) | (next & 0xFFFFFF);
		}

		public void cycleAlpha() {
			int a = this.value >>> 24 & 0xFF;
			a = a >= 0xFF ? 0x40 : (a >= 0xC0 ? 0xFF : (a >= 0x80 ? 0xC0 : 0x80));
			this.value = (a << 24) | (this.value & 0xFFFFFF);
		}

		@Override
		public String display() {
			String hex = Integer.toHexString(this.value).toUpperCase();
			while (hex.length() < 8) {
				hex = "0" + hex;
			}
			return "#" + hex;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement element) {
			if (element.isJsonPrimitive()) {
				this.value = (int)element.getAsLong();
			}
		}
	}

	/** GLFW key code; -1 means unbound. */
	public static final class Key extends Setting<Integer> {
		public Key(String id, String name, int def) {
			super(id, name, def);
		}

		public int key() {
			return this.value;
		}

		public boolean matches(int key) {
			return this.value >= 0 && this.value == key;
		}

		@Override
		public String display() {
			if (this.value < 0) {
				return "NONE";
			}
			try {
				return InputConstants.Type.KEYSYM.getOrCreate(this.value).getDisplayName().getString().toUpperCase();
			} catch (RuntimeException e) {
				return "KEY " + this.value;
			}
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement element) {
			if (element.isJsonPrimitive()) {
				this.value = element.getAsInt();
			}
		}
	}
}

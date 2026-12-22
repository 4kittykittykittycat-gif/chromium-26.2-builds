package net.lunar.client.setting;

import org.json.JSONObject;

public final class NumberSetting extends Setting {
	private final double min;
	private final double max;
	private final double step;
	private double value;

	public NumberSetting(String id, String name, double defaultValue, double min, double max, double step) {
		super(id, name);
		this.min = min;
		this.max = max;
		this.step = step;
		this.value = clamp(defaultValue);
	}

	public double get() {
		return value;
	}

	public double min() {
		return min;
	}

	public double max() {
		return max;
	}

	public float getFloat() {
		return (float) value;
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public void set(double value) {
		this.value = clamp(value);
	}

	private double clamp(double v) {
		if (step > 0) {
			v = min + Math.round((v - min) / step) * step;
		}
		return v < min ? min : (v > max ? max : v);
	}

	@Override
	public String displayValue() {
		if (step >= 1.0) {
			return Integer.toString(getInt());
		}
		double rounded = Math.round(value * 100.0) / 100.0;
		return Double.toString(rounded);
	}

	@Override
	public void cycle(boolean backwards) {
		double next = value + (backwards ? -step : step);
		if (next > max + 1e-9) {
			next = min;
		} else if (next < min - 1e-9) {
			next = max;
		}
		set(next);
	}

	@Override
	public void write(JSONObject out) {
		out.put(id(), value);
	}

	@Override
	public void read(JSONObject in) {
		if (in.has(id())) {
			set(in.optDouble(id(), value));
		}
	}
}

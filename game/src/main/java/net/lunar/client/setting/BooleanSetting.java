package net.lunar.client.setting;

import org.json.JSONObject;

public final class BooleanSetting extends Setting {
	private boolean value;

	public BooleanSetting(String id, String name, boolean defaultValue) {
		super(id, name);
		this.value = defaultValue;
	}

	public boolean get() {
		return value;
	}

	public void set(boolean value) {
		this.value = value;
	}

	@Override
	public String displayValue() {
		return value ? "On" : "Off";
	}

	@Override
	public void cycle(boolean backwards) {
		value = !value;
	}

	@Override
	public void write(JSONObject out) {
		out.put(id(), value);
	}

	@Override
	public void read(JSONObject in) {
		if (in.has(id())) {
			value = in.optBoolean(id(), value);
		}
	}
}

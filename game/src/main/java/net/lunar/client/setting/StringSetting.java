package net.lunar.client.setting;

import org.json.JSONObject;

/** Free text (sticky note text, auto-text messages). Edited in a small text screen. */
public final class StringSetting extends Setting {
	private final int maxLength;
	private String value;

	public StringSetting(String id, String name, String defaultValue, int maxLength) {
		super(id, name);
		this.value = defaultValue;
		this.maxLength = maxLength;
	}

	public String get() {
		return value;
	}

	public void set(String v) {
		value = v == null ? "" : (v.length() > maxLength ? v.substring(0, maxLength) : v);
	}

	public int maxLength() {
		return maxLength;
	}

	@Override
	public String displayValue() {
		return value.length() > 18 ? value.substring(0, 17) + "…" : (value.isEmpty() ? "(empty)" : value);
	}

	@Override
	public void cycle(boolean backwards) {
		// edited through LunarTextInputScreen
	}

	@Override
	public void write(JSONObject out) {
		out.put(id(), value);
	}

	@Override
	public void read(JSONObject in) {
		if (in.has(id())) {
			set(in.optString(id(), value));
		}
	}
}

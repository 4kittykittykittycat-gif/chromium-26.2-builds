package net.lunar.client.setting;

import org.json.JSONObject;

public final class ModeSetting extends Setting {
	private final String[] modes;
	private int index;

	public ModeSetting(String id, String name, String defaultMode, String... modes) {
		super(id, name);
		this.modes = modes;
		this.index = Math.max(0, indexOf(defaultMode));
	}

	private int indexOf(String mode) {
		for (int i = 0; i < modes.length; i++) {
			if (modes[i].equals(mode)) {
				return i;
			}
		}
		return -1;
	}

	public String get() {
		return modes[index];
	}

	public boolean is(String mode) {
		return modes[index].equals(mode);
	}

	@Override
	public String displayValue() {
		return get();
	}

	@Override
	public void cycle(boolean backwards) {
		index = (index + (backwards ? modes.length - 1 : 1)) % modes.length;
	}

	@Override
	public void write(JSONObject out) {
		out.put(id(), get());
	}

	@Override
	public void read(JSONObject in) {
		int i = indexOf(in.optString(id(), get()));
		if (i >= 0) {
			index = i;
		}
	}
}

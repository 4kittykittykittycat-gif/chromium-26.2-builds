package net.lunar.client.setting;

import org.json.JSONObject;

/** A single persisted module option. Subclasses keep values primitive so TeaVM stays happy. */
public abstract class Setting {
	private final String id;
	private final String name;

	protected Setting(String id, String name) {
		this.id = id;
		this.name = name;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	/** Human readable value for the mod menu. */
	public abstract String displayValue();

	/** Advance to the next value (left click in the mod menu). */
	public abstract void cycle(boolean backwards);

	public abstract void write(JSONObject out);

	public abstract void read(JSONObject in);
}

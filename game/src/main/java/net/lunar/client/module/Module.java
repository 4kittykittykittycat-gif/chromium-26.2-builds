package net.lunar.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.lunar.client.setting.Setting;
import net.minecraft.client.Minecraft;
import org.json.JSONObject;

/**
 * Base for every Lunar feature. The id matches Lunar's feature key (e.g. "KEYSTROKES")
 * so configs and the roadmap line up with the original client.
 */
public abstract class Module {
	protected final Minecraft mc = Minecraft.getInstance();

	private final String id;
	private final String name;
	private final String description;
	private final ModuleCategory category;
	private final List<Setting> settings = new ArrayList<>();
	private boolean enabled;

	protected Module(String id, String name, String description, ModuleCategory category, boolean enabledByDefault) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = enabledByDefault;
	}

	protected final <T extends Setting> T add(T setting) {
		settings.add(setting);
		return setting;
	}

	public final String id() {
		return id;
	}

	public final String name() {
		return name;
	}

	public final String description() {
		return description;
	}

	public final ModuleCategory category() {
		return category;
	}

	public final List<Setting> settings() {
		return Collections.unmodifiableList(settings);
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Called every client tick (20/s) while enabled. */
	public void onTick() {
	}

	public JSONObject save() {
		JSONObject out = new JSONObject();
		out.put("enabled", enabled);
		JSONObject s = new JSONObject();
		for (Setting setting : settings) {
			setting.write(s);
		}
		out.put("settings", s);
		return out;
	}

	public void load(JSONObject in) {
		JSONObject s = in.optJSONObject("settings");
		if (s != null) {
			for (Setting setting : settings) {
				setting.read(s);
			}
		}
		// Apply settings first so onEnable sees saved values.
		setEnabled(in.optBoolean("enabled", enabled));
	}
}

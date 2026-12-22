package net.lunar.client.config;

import java.nio.charset.StandardCharsets;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleManager;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import org.json.JSONObject;

/**
 * Saves every module's state as one JSON blob in browser storage (the same mechanism
 * Eaglercraft uses for relays and profiles). Writes are debounced to avoid hammering IndexedDB.
 */
public final class LunarConfig {
	private static final String STORAGE_KEY = "lunar_config";
	private static final int VERSION = 1;
	private static final int SAVE_DELAY_TICKS = 40;

	private final ModuleManager modules;
	private int saveCountdown = -1;

	public LunarConfig(ModuleManager modules) {
		this.modules = modules;
	}

	public void load() {
		byte[] raw;
		try {
			raw = EagRuntime.getStorage(STORAGE_KEY);
		} catch (Throwable t) {
			return;
		}
		if (raw == null || raw.length == 0) {
			return;
		}
		try {
			JSONObject root = new JSONObject(new String(raw, StandardCharsets.UTF_8));
			JSONObject mods = root.optJSONObject("modules");
			if (mods == null) {
				return;
			}
			for (Module m : modules.all()) {
				JSONObject data = mods.optJSONObject(m.id());
				if (data != null) {
					m.load(data);
				}
			}
		} catch (Throwable t) {
			// Corrupt config: keep defaults rather than crash the client.
		}
	}

	public void saveNow() {
		saveCountdown = -1;
		JSONObject root = new JSONObject();
		root.put("version", VERSION);
		JSONObject mods = new JSONObject();
		for (Module m : modules.all()) {
			mods.put(m.id(), m.save());
		}
		root.put("modules", mods);
		try {
			EagRuntime.setStorage(STORAGE_KEY, root.toString().getBytes(StandardCharsets.UTF_8));
		} catch (Throwable ignored) {
		}
	}

	/** Mark dirty; the actual write happens a couple of seconds later on the tick. */
	public void markDirty() {
		saveCountdown = SAVE_DELAY_TICKS;
	}

	public void tick() {
		if (saveCountdown > 0 && --saveCountdown == 0) {
			saveNow();
		}
	}
}

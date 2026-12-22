package gg.dawn.eagler;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Base for every Dawn module (Dawn's {@code hew} class, minus Guice). */
public abstract class Module {
	public enum Category {
		HUD("HUD"),
		PVP("PvP"),
		VISUAL("Visual"),
		PERFORMANCE("Performance"),
		UTILITY("Utility");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public final String id;
	public final String name;
	public final String description;
	public final Category category;
	private boolean enabled;
	private final boolean defaultEnabled;
	public final List<Setting<?>> settings = new ArrayList<>();
	protected final Minecraft mc = Minecraft.getInstance();

	protected Module(String id, String name, String description, Category category, boolean defaultEnabled) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled;
		this.defaultEnabled = defaultEnabled;
	}

	protected <S extends Setting<?>> S add(S setting) {
		this.settings.add(setting);
		return setting;
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled != enabled) {
			this.enabled = enabled;
			if (enabled) {
				this.onEnable();
			} else {
				this.onDisable();
			}
			DawnClient.markDirty();
		}
	}

	public void toggle() {
		this.setEnabled(!this.enabled);
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Called once per client tick (20/s) while enabled. */
	public void tick() {
	}

	/** Full-screen overlay drawn every frame with the HUD while enabled. */
	public void renderOverlay(GuiGraphicsExtractor g) {
	}

	/** Key press while no screen is open; return true to consume it. */
	public boolean onKey(int key, int action) {
		return false;
	}

	public JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("enabled", this.enabled);
		JsonObject s = new JsonObject();
		for (Setting<?> setting : this.settings) {
			s.add(setting.id, setting.save());
		}
		o.add("settings", s);
		return o;
	}

	public void load(JsonObject o) {
		if (o.has("enabled")) {
			this.enabled = o.get("enabled").getAsBoolean();
		}
		if (o.has("settings") && o.get("settings").isJsonObject()) {
			JsonObject s = o.getAsJsonObject("settings");
			for (Setting<?> setting : this.settings) {
				JsonElement e = s.get(setting.id);
				if (e != null) {
					try {
						setting.load(e);
					} catch (RuntimeException ignored) {
					}
				}
			}
		}
	}

	public void resetAll() {
		this.enabled = this.defaultEnabled;
		for (Setting<?> setting : this.settings) {
			setting.reset();
		}
	}
}

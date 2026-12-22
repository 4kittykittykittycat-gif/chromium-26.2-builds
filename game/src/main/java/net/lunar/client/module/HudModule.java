package net.lunar.client.module;

import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.json.JSONObject;

/**
 * A draggable HUD element. Position is stored as a fraction of the scaled screen
 * (0..1 for the element's top-left), so layouts survive window and GUI-scale changes.
 */
public abstract class HudModule extends Module {
	protected final NumberSetting scale = add(new NumberSetting("scale", "Scale", 1.0, 0.5, 2.0, 0.1));

	private float relX;
	private float relY;

	protected HudModule(String id, String name, String description, boolean enabledByDefault, float defaultRelX, float defaultRelY) {
		super(id, name, description, ModuleCategory.HUD, enabledByDefault);
		this.relX = defaultRelX;
		this.relY = defaultRelY;
	}

	/** Unscaled width in GUI pixels. */
	public abstract int width();

	/** Unscaled height in GUI pixels. */
	public abstract int height();

	/**
	 * Draw at the local origin (0,0). The caller has already translated and scaled.
	 * @param editing true inside the HUD editor, so modules can show sample data.
	 */
	public abstract void render(GuiGraphicsExtractor g, float partialTicks, boolean editing);

	public float scaleFactor() {
		return scale.getFloat();
	}

	public int screenX(int screenWidth) {
		int w = Math.round(width() * scaleFactor());
		return clamp(Math.round(relX * screenWidth), 0, Math.max(0, screenWidth - w));
	}

	public int screenY(int screenHeight) {
		int h = Math.round(height() * scaleFactor());
		return clamp(Math.round(relY * screenHeight), 0, Math.max(0, screenHeight - h));
	}

	public void setScreenPos(int x, int y, int screenWidth, int screenHeight) {
		relX = screenWidth <= 0 ? 0 : (float) x / screenWidth;
		relY = screenHeight <= 0 ? 0 : (float) y / screenHeight;
	}

	private static int clamp(int v, int lo, int hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}

	public final void renderAt(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		float s = scaleFactor();
		g.pose().pushMatrix();
		g.pose().translate(screenX(sw), screenY(sh));
		g.pose().scale(s, s);
		render(g, partialTicks, editing);
		g.pose().popMatrix();
	}

	@Override
	public JSONObject save() {
		JSONObject out = super.save();
		out.put("x", relX);
		out.put("y", relY);
		return out;
	}

	@Override
	public void load(JSONObject in) {
		relX = (float) in.optDouble("x", relX);
		relY = (float) in.optDouble("y", relY);
		super.load(in);
	}

	/** Shared helper for the common Lunar-style "boxed text" look. */
	protected static BooleanSetting backgroundSetting() {
		return new BooleanSetting("background", "Background", true);
	}
}

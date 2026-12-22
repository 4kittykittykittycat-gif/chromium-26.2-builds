package gg.dawn.eagler;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A module that draws a movable element on the HUD. Position is stored as a
 * fraction of the scaled screen so layouts survive window and GUI-scale
 * changes, like Dawn's HUD editor.
 */
public abstract class HudModule extends Module {
	public double x;
	public double y;
	private final double defaultX;
	private final double defaultY;
	public final Setting.Num scale;
	public final Setting.Bool background;
	public final Setting.Color backgroundColor;
	public final Setting.Color textColor;
	public final Setting.Bool textShadow;

	protected HudModule(String id, String name, String description, Category category, boolean defaultEnabled, double defaultX, double defaultY) {
		super(id, name, description, category, defaultEnabled);
		this.x = this.defaultX = defaultX;
		this.y = this.defaultY = defaultY;
		this.scale = this.add(new Setting.Num("scale", "Scale", 1.0, 0.5, 2.5, 0.05, "x"));
		this.background = this.add(new Setting.Bool("background", "Background", true));
		this.backgroundColor = this.add(new Setting.Color("backgroundColor", "Background Color", 0x6F000000));
		this.textColor = this.add(new Setting.Color("textColor", "Text Color", 0xFFFFFFFF));
		this.textShadow = this.add(new Setting.Bool("textShadow", "Text Shadow", true));
	}

	/** Unscaled width of the element. */
	public abstract int width();

	/** Unscaled height of the element. */
	public abstract int height();

	/** Draw at the origin; the caller has already translated and scaled. */
	public abstract void render(GuiGraphicsExtractor g, boolean editor);

	/** True for elements that must be drawn in screen space (e.g. 3D player model). */
	public boolean absolute() {
		return false;
	}

	/** Screen-space drawing for {@link #absolute()} elements. */
	public void renderAbsolute(GuiGraphicsExtractor g, int x, int y, float scale, boolean editor) {
	}

	/** Whether to draw outside the editor (e.g. hide when nothing to show). */
	public boolean visible() {
		return true;
	}

	protected Font font() {
		return this.mc.font;
	}

	protected void drawBackground(GuiGraphicsExtractor g, int w, int h) {
		if (this.background.on()) {
			g.fill(0, 0, w, h, this.backgroundColor.argb());
		}
	}

	protected void drawText(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		g.text(this.font(), text, x, y, color, this.textShadow.on());
	}

	public float scale() {
		return this.scale.asFloat();
	}

	public int screenX(int screenWidth) {
		int w = Math.round(this.width() * this.scale());
		int px = (int)Math.round(this.x * screenWidth);
		return Math.max(0, Math.min(screenWidth - w, px));
	}

	public int screenY(int screenHeight) {
		int h = Math.round(this.height() * this.scale());
		int py = (int)Math.round(this.y * screenHeight);
		return Math.max(0, Math.min(screenHeight - h, py));
	}

	public void setScreenPos(int px, int py, int screenWidth, int screenHeight) {
		this.x = screenWidth <= 0 ? 0.0 : (double)px / screenWidth;
		this.y = screenHeight <= 0 ? 0.0 : (double)py / screenHeight;
		DawnClient.markDirty();
	}

	@Override
	public JsonObject save() {
		JsonObject o = super.save();
		o.addProperty("x", this.x);
		o.addProperty("y", this.y);
		return o;
	}

	@Override
	public void load(JsonObject o) {
		super.load(o);
		if (o.has("x")) {
			this.x = o.get("x").getAsDouble();
		}
		if (o.has("y")) {
			this.y = o.get("y").getAsDouble();
		}
	}

	@Override
	public void resetAll() {
		super.resetAll();
		this.x = this.defaultX;
		this.y = this.defaultY;
	}

	/** A HUD element that is a single line of text, e.g. "FPS: 144". */
	public abstract static class Text extends HudModule {
		public final Setting.Mode style;
		protected final String label;

		protected Text(String id, String name, String description, boolean defaultEnabled, double dx, double dy, String label) {
			super(id, name, description, Category.HUD, defaultEnabled, dx, dy);
			this.label = label;
			this.style = this.add(new Setting.Mode("style", "Style", 0, "Label: Value", "[Label: Value]", "Value Label", "Value"));
		}

		protected abstract String value();

		protected String line() {
			String v = this.value();
			if (this.label.isEmpty()) {
				return v;
			}
			switch (this.style.get()) {
				case 1:
					return "[" + this.label + ": " + v + "]";
				case 2:
					return v + " " + this.label;
				case 3:
					return v;
				default:
					return this.label + ": " + v;
			}
		}

		@Override
		public int width() {
			return this.font().width(this.line()) + (this.background.on() ? 8 : 0);
		}

		@Override
		public int height() {
			return this.background.on() ? 16 : 9;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			String text = this.line();
			int w = this.width();
			int h = this.height();
			this.drawBackground(g, w, h);
			int pad = this.background.on() ? 4 : 0;
			this.drawText(g, text, pad, this.background.on() ? 4 : 0, this.textColor.argb());
		}
	}
}

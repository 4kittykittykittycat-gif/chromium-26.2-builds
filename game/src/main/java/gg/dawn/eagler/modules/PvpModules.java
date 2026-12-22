package gg.dawn.eagler.modules;

import gg.dawn.eagler.DawnClient;
import gg.dawn.eagler.HudModule;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Dawn's PvP category. */
public final class PvpModules {
	private PvpModules() {
	}

	static boolean matches(KeyMapping mapping, int key) {
		try {
			return mapping.matches(new KeyEvent(key, 0, 0));
		} catch (RuntimeException e) {
			return false;
		}
	}

	// --------------------------------------------------------------- Toggle Sprint

	public static final class ToggleSprint extends HudModule {
		public final Setting.Bool toggleSprint;
		public final Setting.Bool toggleSneak;
		public final Setting.Bool showText;
		private boolean sprinting;
		private boolean sneaking;

		public ToggleSprint() {
			super("togglesprint", "Toggle Sprint", "Toggle sprinting and sneaking with one press", Category.PVP, true, 0.005, 0.345);
			this.toggleSprint = this.add(new Setting.Bool("toggleSprint", "Toggle Sprint", true));
			this.toggleSneak = this.add(new Setting.Bool("toggleSneak", "Toggle Sneak", false));
			this.showText = this.add(new Setting.Bool("showText", "Show HUD Text", true));
			this.background.set(false);
		}

		@Override
		public boolean onKey(int key, int action) {
			if (action != 1) {
				return false;
			}
			var o = this.mc.options;
			if (this.toggleSprint.on() && !o.toggleSprint().get() && matches(o.keySprint, key)) {
				this.sprinting = !this.sprinting;
				if (!this.sprinting) {
					o.keySprint.setDown(false);
				}
			}
			if (this.toggleSneak.on() && !o.toggleCrouch().get() && matches(o.keyShift, key)) {
				this.sneaking = !this.sneaking;
				if (!this.sneaking) {
					o.keyShift.setDown(false);
				}
			}
			return false;
		}

		@Override
		public void tick() {
			var o = this.mc.options;
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			if (this.sprinting && this.toggleSprint.on() && !o.toggleSprint().get()) {
				o.keySprint.setDown(true);
			}
			if (this.sneaking && this.toggleSneak.on() && !o.toggleCrouch().get() && this.mc.gui.screen() == null) {
				o.keyShift.setDown(true);
			}
		}

		@Override
		protected void onDisable() {
			if (this.sprinting) {
				this.mc.options.keySprint.setDown(false);
			}
			if (this.sneaking) {
				this.mc.options.keyShift.setDown(false);
			}
			this.sprinting = false;
			this.sneaking = false;
		}

		private String text(boolean editor) {
			LocalPlayer p = this.mc.player;
			var o = this.mc.options;
			if (p != null && p.getAbilities().flying) {
				return "[Flying]";
			}
			if (this.sneaking) {
				return "[Sneaking (Toggled)]";
			}
			if (o.keyShift.isDown()) {
				return "[Sneaking (Key Held)]";
			}
			if (this.sprinting) {
				return "[Sprinting (Toggled)]";
			}
			if (p != null && p.isSprinting()) {
				return "[Sprinting (Vanilla)]";
			}
			return editor ? "[Sprinting (Toggled)]" : "";
		}

		@Override
		public boolean visible() {
			return this.showText.on() && !this.text(false).isEmpty();
		}

		@Override
		public int width() {
			return this.font().width(this.text(true)) + (this.background.on() ? 8 : 0);
		}

		@Override
		public int height() {
			return this.background.on() ? 16 : 9;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			String t = this.text(editor);
			this.drawBackground(g, this.width(), this.height());
			int pad = this.background.on() ? 4 : 0;
			this.drawText(g, t, pad, pad, this.textColor.argb());
		}
	}

	// --------------------------------------------------------------- Zoom

	public static final class Zoom extends Module {
		public final Setting.Key key;
		public final Setting.Mode mode;
		public final Setting.Num factor;
		public final Setting.Bool smooth;
		public final Setting.Bool scroll;
		public final Setting.Bool reduceSensitivity;
		private boolean toggled;
		private double scrollFactor = -1.0;
		private float current = 1F;
		private long lastFrame;

		public Zoom() {
			super("zoom", "Zoom", "Zoom in with a key, like OptiFine", Category.PVP, true);
			this.key = this.add(new Setting.Key("key", "Zoom Key", 67)); // C
			this.mode = this.add(new Setting.Mode("mode", "Mode", 0, "Hold", "Toggle"));
			this.factor = this.add(new Setting.Num("factor", "Zoom Amount", 4.0, 1.5, 20.0, 0.5, "x"));
			this.smooth = this.add(new Setting.Bool("smooth", "Smooth Zoom", true));
			this.scroll = this.add(new Setting.Bool("scroll", "Scroll To Adjust", true));
			this.reduceSensitivity = this.add(new Setting.Bool("reduceSensitivity", "Reduce Sensitivity", true));
		}

		public boolean zooming() {
			if (this.mc.gui.screen() != null) {
				return this.mode.get() == 1 && this.toggled;
			}
			return this.mode.get() == 1 ? this.toggled : DawnClient.isHeld(this.key.key());
		}

		@Override
		public boolean onKey(int key, int action) {
			if (this.key.matches(key)) {
				if (action == 1 && this.mode.get() == 1) {
					this.toggled = !this.toggled;
				}
				if (action == 0 && this.mode.get() == 0) {
					this.scrollFactor = -1.0;
				}
				return true;
			}
			return false;
		}

		public boolean onScroll(double amount) {
			if (!this.zooming() || !this.scroll.on() || amount == 0.0) {
				return false;
			}
			double f = this.scrollFactor > 0.0 ? this.scrollFactor : this.factor.get();
			f *= amount > 0 ? 1.25 : 0.8;
			this.scrollFactor = Math.max(1.0, Math.min(50.0, f));
			return true;
		}

		private float target() {
			if (!this.zooming()) {
				return 1F;
			}
			double f = this.scrollFactor > 0.0 ? this.scrollFactor : this.factor.get();
			return (float)(1.0 / f);
		}

		public float fovMultiplier() {
			long now = System.currentTimeMillis();
			float dt = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.lastFrame) / 1000F);
			this.lastFrame = now;
			float t = this.target();
			if (!this.smooth.on()) {
				this.current = t;
			} else {
				float k = 1F - (float)Math.exp(-dt * 14.0);
				this.current += (t - this.current) * k;
				if (Math.abs(this.current - t) < 0.001F) {
					this.current = t;
				}
			}
			return this.current;
		}

		public double sensitivityMultiplier() {
			return this.reduceSensitivity.on() && this.current < 0.999F ? this.current : 1.0;
		}

		@Override
		protected void onDisable() {
			this.toggled = false;
			this.current = 1F;
		}
	}

	// --------------------------------------------------------------- Perspective

	/** Dawn's Perspective module: freelook around your player. */
	public static final class Perspective extends Module {
		public final Setting.Key key;
		public final Setting.Mode mode;
		public final Setting.Bool invertPitch;
		private boolean toggled;
		private boolean active;
		private CameraType previous;
		private float yaw;
		private float pitch;

		public Perspective() {
			super("perspective", "Perspective", "Look around your player without turning", Category.PVP, true);
			this.key = this.add(new Setting.Key("key", "Perspective Key", 342)); // Left Alt
			this.mode = this.add(new Setting.Mode("mode", "Mode", 0, "Hold", "Toggle"));
			this.invertPitch = this.add(new Setting.Bool("invertPitch", "Invert Pitch", false));
		}

		private boolean wanted() {
			if (this.mc.player == null) {
				return false;
			}
			return this.mode.get() == 1 ? this.toggled : DawnClient.isHeld(this.key.key());
		}

		private void update() {
			boolean want = this.wanted();
			if (want && !this.active) {
				LocalPlayer p = this.mc.player;
				this.yaw = p.getYRot();
				this.pitch = p.getXRot();
				this.previous = this.mc.options.getCameraType();
				this.mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				this.active = true;
			} else if (!want && this.active) {
				this.active = false;
				if (this.previous != null) {
					this.mc.options.setCameraType(this.previous);
				}
				this.previous = null;
			}
		}

		public boolean active() {
			this.update();
			return this.active;
		}

		@Override
		public boolean onKey(int key, int action) {
			if (this.key.matches(key)) {
				if (action == 1 && this.mode.get() == 1) {
					this.toggled = !this.toggled;
				}
				this.update();
				return true;
			}
			return false;
		}

		@Override
		public void tick() {
			this.update();
		}

		public boolean turn(double dx, double dy) {
			if (!this.active()) {
				return false;
			}
			this.yaw += (float)(dx * 0.15);
			float dp = (float)(dy * 0.15);
			this.pitch = Mth.clamp(this.pitch + (this.invertPitch.on() ? -dp : dp), -90F, 90F);
			return true;
		}

		public float yaw() {
			return this.yaw;
		}

		public float pitch() {
			return this.pitch;
		}

		@Override
		protected void onDisable() {
			this.toggled = false;
			if (this.active) {
				this.active = false;
				if (this.previous != null) {
					this.mc.options.setCameraType(this.previous);
				}
			}
		}
	}

	// --------------------------------------------------------------- Crosshair

	public static final class Crosshair extends Module {
		public final Setting.Mode style;
		public final Setting.Color color;
		public final Setting.Num length;
		public final Setting.Num thickness;
		public final Setting.Num gap;
		public final Setting.Bool dot;
		public final Setting.Bool outline;

		public Crosshair() {
			super("crosshair", "Custom Crosshair", "Replace the crosshair with your own", Category.PVP, false);
			this.style = this.add(new Setting.Mode("style", "Style", 0, "Cross", "Dot", "T-Shape", "Square", "X-Cross"));
			this.color = this.add(new Setting.Color("color", "Color", 0xFFFFFFFF));
			this.length = this.add(new Setting.Num("length", "Length", 4, 1, 12, 1));
			this.thickness = this.add(new Setting.Num("thickness", "Thickness", 1, 1, 4, 1));
			this.gap = this.add(new Setting.Num("gap", "Gap", 2, 0, 8, 1));
			this.dot = this.add(new Setting.Bool("dot", "Center Dot", false));
			this.outline = this.add(new Setting.Bool("outline", "Outline", true));
		}

		private void rect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
			if (this.outline.on()) {
				g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xC0000000);
			}
			g.fill(x0, y0, x1, y1, this.color.argb());
		}

		public boolean render(GuiGraphicsExtractor g) {
			int cx = g.guiWidth() / 2;
			int cy = g.guiHeight() / 2;
			int t = this.thickness.asInt();
			int l = this.length.asInt();
			int gp = this.gap.asInt();
			int h0 = t / 2;
			int h1 = t - h0;
			switch (this.style.get()) {
				case 1:
					this.rect(g, cx - h0 - 1, cy - h0 - 1, cx + h1 + 1, cy + h1 + 1);
					return true;
				case 3:
					int r = gp + l;
					this.rect(g, cx - r, cy - r, cx + r, cy - r + t);
					this.rect(g, cx - r, cy + r - t, cx + r, cy + r);
					this.rect(g, cx - r, cy - r + t, cx - r + t, cy + r - t);
					this.rect(g, cx + r - t, cy - r + t, cx + r, cy + r - t);
					break;
				case 4:
					for (int i = gp; i < gp + l; i++) {
						this.rect(g, cx + i, cy + i, cx + i + t, cy + i + t);
						this.rect(g, cx - i - t, cy + i, cx - i, cy + i + t);
						this.rect(g, cx + i, cy - i - t, cx + i + t, cy - i);
						this.rect(g, cx - i - t, cy - i - t, cx - i, cy - i);
					}
					break;
				default:
					boolean top = this.style.get() != 2;
					if (top) {
						this.rect(g, cx - h0, cy - gp - l, cx + h1, cy - gp);
					}
					this.rect(g, cx - h0, cy + gp, cx + h1, cy + gp + l);
					this.rect(g, cx - gp - l, cy - h0, cx - gp, cy + h1);
					this.rect(g, cx + gp, cy - h0, cx + gp + l, cy + h1);
					break;
			}
			if (this.dot.on()) {
				this.rect(g, cx - h0, cy - h0, cx + h1, cy + h1);
			}
			return true;
		}
	}
}

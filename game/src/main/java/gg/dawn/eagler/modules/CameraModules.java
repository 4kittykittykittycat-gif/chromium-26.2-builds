package gg.dawn.eagler.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import gg.dawn.eagler.DawnClient;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

/** Dawn's camera-related modules. */
public final class CameraModules {
	private CameraModules() {
	}

	/** Switches the camera type while a condition holds, then restores it. */
	abstract static class CameraSwitcher extends Module {
		private boolean active;
		private CameraType previous;

		CameraSwitcher(String id, String name, String description, boolean def) {
			super(id, name, description, Category.PVP, def);
		}

		protected abstract boolean wanted();

		protected abstract CameraType target();

		protected void update() {
			boolean want = this.mc.player != null && this.wanted() && !DawnClient.isFreelooking();
			if (want && !this.active) {
				this.previous = this.mc.options.getCameraType();
				this.mc.options.setCameraType(this.target());
				this.active = true;
			} else if (!want && this.active) {
				this.active = false;
				if (this.previous != null) {
					this.mc.options.setCameraType(this.previous);
				}
				this.previous = null;
			}
		}

		@Override
		public void tick() {
			this.update();
		}

		@Override
		protected void onDisable() {
			if (this.active && this.previous != null) {
				this.mc.options.setCameraType(this.previous);
			}
			this.active = false;
			this.previous = null;
		}
	}

	// --------------------------------------------------------------- FOV Changer

	public static final class FovChanger extends Module {
		public final Setting.Bool staticFov;
		public final Setting.Bool customFov;
		public final Setting.Num fov;

		public FovChanger() {
			super("fovchanger", "FOV Changer", "Customize your field of view", Category.VISUAL, false);
			this.staticFov = this.add(new Setting.Bool("staticFov", "Disable Dynamic FOV", true));
			this.customFov = this.add(new Setting.Bool("customFov", "Custom FOV", false));
			this.fov = this.add(new Setting.Num("fov", "FOV", 90, 30, 150, 1));
		}

		public float modifier(float vanilla) {
			return this.staticFov.on() ? 1.0F : vanilla;
		}

		public float fov(float fov) {
			if (!this.customFov.on()) {
				return fov;
			}
			int base = Math.max(1, this.mc.options.fov().get());
			return fov / base * this.fov.asFloat();
		}
	}

	// --------------------------------------------------------------- Camera

	public static final class Camera extends Module {
		public final Setting.Bool noHurtCam;
		public final Setting.Num distance;
		public final Setting.Bool noClip;

		public Camera() {
			super("camera", "Camera", "Hurt camera, third-person distance and clipping", Category.VISUAL, false);
			this.noHurtCam = this.add(new Setting.Bool("noHurtCam", "Disable Hurt Camera", true));
			this.distance = this.add(new Setting.Num("distance", "Third Person Distance", 4.0, 1.0, 12.0, 0.5));
			this.noClip = this.add(new Setting.Bool("noClip", "Camera Passes Through Blocks", false));
		}

		public float distance(float vanilla) {
			return vanilla / 4.0F * this.distance.asFloat();
		}
	}

	// --------------------------------------------------------------- Snaplook

	public static final class Snaplook extends CameraSwitcher {
		public final Setting.Key key;

		public Snaplook() {
			super("snaplook", "Snaplook", "Hold a key to look behind you", false);
			this.key = this.add(new Setting.Key("key", "Snaplook Key", 86)); // V
		}

		@Override
		protected boolean wanted() {
			return DawnClient.isHeld(this.key.key());
		}

		@Override
		protected CameraType target() {
			return CameraType.THIRD_PERSON_FRONT;
		}

		@Override
		public boolean onKey(int key, int action) {
			if (this.key.matches(key)) {
				this.update();
				return true;
			}
			return false;
		}
	}

	// --------------------------------------------------------------- Auto Perspective

	public static final class AutoPerspective extends CameraSwitcher {
		public final Setting.Bool elytra;
		public final Setting.Bool riding;
		public final Setting.Bool swimming;

		public AutoPerspective() {
			super("autoperspective", "Auto Perspective", "Switch to third person while flying or riding", false);
			this.elytra = this.add(new Setting.Bool("elytra", "While Elytra Flying", true));
			this.riding = this.add(new Setting.Bool("riding", "While Riding", false));
			this.swimming = this.add(new Setting.Bool("swimming", "While Swimming", false));
		}

		@Override
		protected boolean wanted() {
			LocalPlayer p = this.mc.player;
			return p != null
				&& (this.elytra.on() && p.isFallFlying() || this.riding.on() && p.isPassenger() || this.swimming.on() && p.isSwimming());
		}

		@Override
		protected CameraType target() {
			return CameraType.THIRD_PERSON_BACK;
		}
	}

	// --------------------------------------------------------------- ViewModel

	public static final class ViewModel extends Module {
		public final Setting.Num x;
		public final Setting.Num y;
		public final Setting.Num z;
		public final Setting.Num scale;

		public ViewModel() {
			super("viewmodel", "ViewModel", "Move and resize your hands and held items", Category.VISUAL, false);
			this.x = this.add(new Setting.Num("x", "Horizontal", 0.0, -1.0, 1.0, 0.05));
			this.y = this.add(new Setting.Num("y", "Vertical", 0.0, -1.0, 1.0, 0.05));
			this.z = this.add(new Setting.Num("z", "Depth", 0.0, -1.0, 1.0, 0.05));
			this.scale = this.add(new Setting.Num("scale", "Scale", 1.0, 0.25, 2.0, 0.05, "x"));
		}

		public void apply(PoseStack pose, HumanoidArm arm) {
			float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
			pose.translate(this.x.asFloat() * side, this.y.asFloat(), this.z.asFloat());
			float s = this.scale.asFloat();
			if (s != 1.0F) {
				pose.scale(s, s, s);
			}
		}
	}
}

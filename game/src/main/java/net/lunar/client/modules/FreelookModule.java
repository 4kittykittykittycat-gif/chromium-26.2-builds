package net.lunar.client.modules;

import net.lunar.client.Lunar;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.CameraType;

/** Hold the freelook key (default Left Alt) to look around your player without turning. */
public final class FreelookModule extends Module {
	private final BooleanSetting thirdPerson = add(new BooleanSetting("thirdPerson", "Switch To Third Person", true));
	private final BooleanSetting invertPitch = add(new BooleanSetting("invert", "Invert Pitch", false));

	private boolean active;
	private float yaw;
	private float pitch;
	private CameraType previous;

	public FreelookModule() {
		super("FREELOOK", "Freelook", "Look around without changing where your player faces.", ModuleCategory.VISUAL, true);
	}

	@Override
	public void onTick() {
		boolean held = mc.player != null && mc.gui.screen() == null && Lunar.keys().freelook.isDown();
		if (held && !active) {
			active = true;
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			previous = mc.options.getCameraType();
			if (thirdPerson.get() && previous.isFirstPerson()) {
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
		} else if (!held && active) {
			stop();
		}
	}

	private void stop() {
		active = false;
		if (previous != null) {
			mc.options.setCameraType(previous);
			previous = null;
		}
	}

	@Override
	protected void onDisable() {
		if (active) {
			stop();
		}
	}

	public boolean active() {
		return active && isEnabled();
	}

	/** Same maths as Entity.turn(), applied to the free camera instead of the player. */
	public void turn(double xo, double yo) {
		yaw += (float) xo * 0.15f;
		pitch += (float) (invertPitch.get() ? -yo : yo) * 0.15f;
		pitch = Math.max(-90f, Math.min(90f, pitch));
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}
}

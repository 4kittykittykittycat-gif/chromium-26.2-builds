package net.lunar.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Shared combat state for Combo and Reach Display, fed by the attack hook. */
public final class CombatTracker {
	private static final long COMBO_TIMEOUT_MS = 2000L;
	private static final long REACH_SHOW_MS = 3000L;

	private int combo;
	private int lastTargetId = Integer.MIN_VALUE;
	private long lastHitMs;
	private int lastHurtTime;

	private double lastReach = -1;
	private long lastReachMs;

	private Entity lastTarget;

	public Entity lastTarget() {
		return lastTarget;
	}

	public void onAttack(Player player, Entity target) {
		lastTarget = target;
		long now = System.currentTimeMillis();
		if (target.getId() == lastTargetId && now - lastHitMs < COMBO_TIMEOUT_MS) {
			combo++;
		} else {
			combo = 1;
		}
		lastTargetId = target.getId();
		lastHitMs = now;
		lastReach = Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
		lastReachMs = now;
	}

	public void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (combo > 0 && now - lastHitMs > COMBO_TIMEOUT_MS) {
			combo = 0;
		}
		if (mc.player != null) {
			int hurt = mc.player.hurtTime;
			if (hurt > 0 && lastHurtTime == 0) {
				combo = 0; // getting hit ends your combo
			}
			lastHurtTime = hurt;
		}
	}

	public int combo() {
		return combo;
	}

	/** Reach of the last hit in blocks, or -1 when it is stale. */
	public double recentReach() {
		return System.currentTimeMillis() - lastReachMs <= REACH_SHOW_MS ? lastReach : -1;
	}
}

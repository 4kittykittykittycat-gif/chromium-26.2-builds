package net.lunar.client.modules.hud;

import net.lunar.client.module.HudModule;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Lunar's knockback training tools and Horse Stats. All read player state each tick. */
public final class KnockbackModules {
	private KnockbackModules() {
	}

	/** Shared per-tick tracker: hits taken, knockback received, jump timing, ground history. */
	public static final class Tracker {
		public static final int HISTORY = 60;
		public final boolean[] ground = new boolean[HISTORY];
		public final boolean[] hitAt = new boolean[HISTORY];
		public int head;
		public double lastHorizontal = -1;
		public double lastVertical;
		public int lastJumpDelay = -1;
		public int jumpResult; // 0 none, 1 perfect, 2 early, 3 late
		private int lastHurt;
		private boolean wasOnGround = true;
		private int ticksSinceHit = -1;
		private boolean sampleNext;
		private int jumpEvents;

		public int jumpEvents() {
			return jumpEvents;
		}

		public void tick(Minecraft mc) {
			LocalPlayer p = mc.player;
			if (p == null) {
				return;
			}
			boolean hit = p.hurtTime > 0 && lastHurt == 0;
			lastHurt = p.hurtTime;
			if (sampleNext) {
				Vec3 v = p.getDeltaMovement();
				lastHorizontal = Math.sqrt(v.x * v.x + v.z * v.z);
				lastVertical = v.y;
				sampleNext = false;
			}
			if (hit) {
				ticksSinceHit = 0;
				sampleNext = true;
			} else if (ticksSinceHit >= 0) {
				ticksSinceHit++;
				if (ticksSinceHit > 20) {
					ticksSinceHit = -1;
				}
			}
			boolean onGround = p.onGround();
			if (wasOnGround && !onGround && p.getDeltaMovement().y > 0.2 && ticksSinceHit >= 0) {
				lastJumpDelay = ticksSinceHit;
				jumpResult = ticksSinceHit <= 1 ? 1 : 3;
				jumpEvents++;
				ticksSinceHit = -1;
			}
			wasOnGround = onGround;
			ground[head] = onGround;
			hitAt[head] = hit;
			head = (head + 1) % HISTORY;
		}
	}

	public static final Tracker TRACKER = new Tracker();

	public static final class KnockbackStats extends TextHudModule {
		public KnockbackStats() {
			super("KNOCKBACK_STATS", "Knockback Stats", "Shows how much knockback your last hit gave you.", false, 0.005f, 0.35f);
		}

		@Override
		protected String text() {
			if (TRACKER.lastHorizontal < 0) {
				return "KB: --";
			}
			return "KB: " + two(TRACKER.lastHorizontal) + " H / " + two(TRACKER.lastVertical) + " V";
		}

		@Override
		protected String sampleText() {
			return "KB: 0.42 H / 0.36 V";
		}
	}

	public static final class JumpTiming extends TextHudModule {
		public JumpTiming() {
			super("KNOCKBACK_JUMP_TIMING", "Jump Timing", "Shows how many ticks after a hit you jumped (jump reset timing).", false, 0.005f, 0.30f);
		}

		@Override
		protected String text() {
			if (TRACKER.lastJumpDelay < 0) {
				return "Jump: --";
			}
			String verdict = TRACKER.jumpResult == 1 ? "§aPerfect" : "§cLate";
			return "Jump: " + TRACKER.lastJumpDelay + " ticks " + verdict;
		}

		@Override
		protected String sampleText() {
			return "Jump: 1 ticks §aPerfect";
		}
	}

	public static final class KnockbackTrainer extends TextHudModule {
		private final BooleanSetting sounds = add(new BooleanSetting("sounds", "Sound Feedback", true));
		private int seen;

		public KnockbackTrainer() {
			super("KNOCKBACK_TRAINER", "Knockback Trainer", "Practice jump resets: plays a sound and counts perfect jumps.", false, 0.005f, 0.25f);
		}

		private int perfect;
		private int total;

		@Override
		public void onTick() {
			if (TRACKER.jumpEvents() != seen) {
				seen = TRACKER.jumpEvents();
				total++;
				boolean good = TRACKER.jumpResult == 1;
				if (good) {
					perfect++;
				}
				if (sounds.get()) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, good ? 2.0f : 0.6f));
				}
			}
		}

		@Override
		protected void onEnable() {
			perfect = 0;
			total = 0;
		}

		@Override
		protected String text() {
			return "Jump resets: " + perfect + " / " + total;
		}
	}

	public static final class GroundGraph extends HudModule {
		public GroundGraph() {
			super("KNOCKBACK_GROUND_GRAPH", "Knockback Ground Graph", "A graph of when you were on the ground; red ticks are hits.", false, 0.005f, 0.18f);
		}

		@Override
		public int width() {
			return Tracker.HISTORY * 2 + 4;
		}

		@Override
		public int height() {
			return 20;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			g.fill(0, 0, width(), height(), 0x6F000000);
			for (int i = 0; i < Tracker.HISTORY; i++) {
				int idx = (TRACKER.head + i) % Tracker.HISTORY;
				int x = 2 + i * 2;
				boolean onGround = editing ? (i % 12) < 6 : TRACKER.ground[idx];
				int top = onGround ? 12 : 4;
				g.fill(x, top, x + 2, 18, onGround ? 0xFF55FF55 : 0xFF5599FF);
				if (!editing && TRACKER.hitAt[idx]) {
					g.fill(x, 2, x + 2, 18, 0xFFFF5555);
				}
			}
		}
	}

	public static final class HorseStats extends TextHudModule {
		public HorseStats() {
			super("HORSE_STATS", "Horse Stats", "Shows speed, jump height and health of the horse you look at.", false, 0.42f, 0.55f);
		}

		@Override
		protected String text() {
			if (!(mc.hitResult instanceof EntityHitResult eh) || !(eh.getEntity() instanceof AbstractHorse horse)) {
				return "";
			}
			double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16;
			double j = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
			double jump = -0.1817584952 * j * j * j + 3.689713992 * j * j + 2.128599134 * j - 0.343930367;
			return two(speed) + " b/s  " + two(jump) + " blocks  " + Math.round(horse.getMaxHealth() / 2f) + " ❤";
		}

		@Override
		protected String sampleText() {
			return "12.10 b/s  3.20 blocks  13 ❤";
		}
	}

	static String two(double v) {
		return Double.toString(Math.round(v * 100.0) / 100.0);
	}
}

package net.lunar.client.modules;

import java.util.ArrayList;
import java.util.List;
import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Batch 4: option toggles, hotbar numbers, pack list, kill sounds, particles. */
public final class MiscModules {
	private MiscModules() {
	}

	/** Lunar's AUDIO_SUBTITLES. */
	public static final class Subtitles extends Module {
		public Subtitles() {
			super("AUDIO_SUBTITLES", "Audio Subtitles", "Show subtitles for game sounds.", ModuleCategory.QOL, false);
		}

		@Override
		protected void onEnable() {
			mc.options.showSubtitles().set(true);
		}

		@Override
		protected void onDisable() {
			mc.options.showSubtitles().set(false);
		}
	}

	/** Lunar's ATTACK_INDICATOR. */
	public static final class AttackIndicator extends Module {
		private final ModeSetting where = add(new ModeSetting("where", "Position", "Crosshair", "Crosshair", "Hotbar", "Off"));
		private String applied = "";

		public AttackIndicator() {
			super("ATTACK_INDICATOR", "Attack Indicator", "Choose where the attack cooldown indicator shows.", ModuleCategory.PVP, false);
		}

		@Override
		public void onTick() {
			if (where.get().equals(applied)) {
				return;
			}
			applied = where.get();
			AttackIndicatorStatus s = where.is("Crosshair") ? AttackIndicatorStatus.CROSSHAIR
					: where.is("Hotbar") ? AttackIndicatorStatus.HOTBAR : AttackIndicatorStatus.OFF;
			mc.options.attackIndicator().set(s);
		}

		@Override
		protected void onDisable() {
			applied = "";
		}
	}

	/** Lunar's HOTBAR_KEY_OVERLAY: your hotbar keybind on each slot. */
	public static final class HotbarKeyOverlay extends Module {
		public HotbarKeyOverlay() {
			super("HOTBAR_KEY_OVERLAY", "Hotbar Key Overlay", "Shows the key for each hotbar slot.", ModuleCategory.HUD, false);
		}

		public void render(GuiGraphicsExtractor g) {
			if (mc.player == null || mc.player.isSpectator()) {
				return;
			}
			int left = g.guiWidth() / 2 - 91;
			int y = g.guiHeight() - 22;
			for (int i = 0; i < 9; i++) {
				String key = mc.options.keyHotbarSlots[i].getTranslatedKeyMessage().getString();
				if (key.length() > 2) {
					key = key.substring(0, 2);
				}
				g.pose().pushMatrix();
				g.pose().translate(left + i * 20 + 3, y + 3);
				g.pose().scale(0.6f, 0.6f);
				g.text(mc.font, key, 0, 0, 0xFFDDDDDD, true);
				g.pose().popMatrix();
			}
		}
	}

	/** Lunar's PACK_DISPLAY: the resource packs you have on. */
	public static final class PackDisplay extends HudModule {
		public PackDisplay() {
			super("PACK_DISPLAY", "Pack Display", "Lists your active resource packs.", false, 0.005f, 0.50f);
		}

		private List<String> names(boolean editing) {
			List<String> out = new ArrayList<>();
			for (Pack p : mc.getResourcePackRepository().getSelectedPacks()) {
				if (!p.isRequired()) {
					out.add(p.getTitle().getString());
				}
			}
			if (out.isEmpty() && editing) {
				out.add("My Pack 16x");
			}
			return out;
		}

		@Override
		public int width() {
			int w = 60;
			for (String n : names(true)) {
				w = Math.max(w, mc.font.width(n) + 8);
			}
			return w;
		}

		@Override
		public int height() {
			return Math.max(1, names(true).size()) * 11 + 4;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			List<String> ns = names(editing);
			if (ns.isEmpty()) {
				return;
			}
			g.fill(0, 0, width(), ns.size() * 11 + 4, 0x6F000000);
			int y = 3;
			for (String n : ns) {
				g.text(mc.font, n, 4, y, 0xFFFFFFFF, true);
				y += 11;
			}
		}
	}

	/** Lunar's KILL_SOUNDS: a sound when something you hit dies. */
	public static final class KillSounds extends Module {
		private final ModeSetting sound = add(new ModeSetting("sound", "Sound", "Orb", "Orb", "Pling"));
		private final NumberSetting pitch = add(new NumberSetting("pitch", "Pitch", 1.0, 0.5, 2.0, 0.1));
		private Entity watching;
		private long watchUntil;

		public KillSounds() {
			super("KILL_SOUNDS", "Kill Sounds", "Plays a sound when something you hit dies.", ModuleCategory.PVP, false);
		}

		@Override
		public void onTick() {
			Entity t = Lunar.combat().lastTarget();
			long now = System.currentTimeMillis();
			if (t != watching && t instanceof LivingEntity && t.isAlive()) {
				watching = t;
			}
			if (watching != null && t == watching) {
				watchUntil = now + 3000L;
			}
			if (watching instanceof LivingEntity living && !living.isAlive() && now < watchUntil) {
				float p = pitch.getFloat();
				if (sound.is("Pling")) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, p));
				} else {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, p));
				}
				watching = null;
			}
		}
	}

	/** Lunar's PARTICLE_CHANGER: extra hit particles on every attack. */
	public static final class ParticleChanger extends Module {
		private final BooleanSetting alwaysCrit = add(new BooleanSetting("crit", "Always Show Crit Particles", true));
		private final BooleanSetting alwaysSharp = add(new BooleanSetting("sharp", "Always Show Sharpness Particles", false));
		private final NumberSetting multiplier = add(new NumberSetting("multiplier", "Multiplier", 1, 1, 5, 1));

		public ParticleChanger() {
			super("PARTICLE_CHANGER", "Particle Changer", "Show more hit particles when you attack.", ModuleCategory.PVP, false);
		}

		public void onAttack(Entity target) {
			for (int i = 0; i < multiplier.getInt(); i++) {
				if (alwaysCrit.get()) {
					mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
				}
				if (alwaysSharp.get()) {
					mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
				}
			}
		}
	}

	/** Lunar's PING_HUD variant: ping with a colour that shows connection quality. */
	public static final class PingHud extends TextHudModule {
		public PingHud() {
			super("PING_HUD", "Ping HUD", "Your ping, colour-coded by connection quality.", false, 0.005f, 0.55f);
		}

		@Override
		protected String text() {
			if (mc.getConnection() == null || mc.player == null) {
				return "";
			}
			var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info == null) {
				return "";
			}
			int ms = info.getLatency();
			String c = ms < 80 ? "§a" : ms < 150 ? "§e" : ms < 250 ? "§6" : "§c";
			return c + ms + "§r ms";
		}

		@Override
		protected String sampleText() {
			return "§a42§r ms";
		}
	}
}

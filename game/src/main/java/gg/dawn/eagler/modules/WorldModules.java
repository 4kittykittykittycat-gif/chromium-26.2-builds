package gg.dawn.eagler.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dawn modules that change how the world looks. */
public final class WorldModules {
	private WorldModules() {
	}

	// --------------------------------------------------------------- TNT Timer

	public static final class TntTimer extends Module {
		public TntTimer() {
			super("tnttimer", "TNT Timer", "Adds a timer to your TNT explosions", Category.VISUAL, false);
		}

		@Override
		public void tick() {
			if (this.mc.level == null) {
				return;
			}
			for (Entity e : this.mc.level.entitiesForRendering()) {
				if (e instanceof PrimedTnt tnt) {
					int fuse = Math.max(0, tnt.getFuse());
					ChatFormatting color = fuse > 40 ? ChatFormatting.GREEN : (fuse > 20 ? ChatFormatting.YELLOW : ChatFormatting.RED);
					tnt.setCustomName(Component.literal(HudModules.oneDecimal(fuse / 20.0) + "s").withStyle(color));
					tnt.setCustomNameVisible(true);
				}
			}
		}

		@Override
		protected void onDisable() {
			if (this.mc.level == null) {
				return;
			}
			for (Entity e : this.mc.level.entitiesForRendering()) {
				if (e instanceof PrimedTnt tnt) {
					tnt.setCustomName(null);
					tnt.setCustomNameVisible(false);
				}
			}
		}
	}

	// --------------------------------------------------------------- Item Despawn

	public static final class ItemDespawn extends Module {
		public final Setting.Num warnSeconds;

		public ItemDespawn() {
			super("itemdespawn", "Item Despawn", "Make items flash when they're about to despawn", Category.VISUAL, false);
			this.warnSeconds = this.add(new Setting.Num("warnSeconds", "Start Flashing", 30, 5, 120, 5, "s"));
		}

		public boolean hidden(ItemEntity item) {
			int age = item.getAge();
			if (age < 0) {
				return false;
			}
			int remaining = 6000 - age;
			if (remaining > this.warnSeconds.asInt() * 20) {
				return false;
			}
			int period = remaining < 100 ? 2 : (remaining < 300 ? 4 : 8);
			return (age / period) % 2 == 0;
		}
	}

	// --------------------------------------------------------------- Hitbox

	public static final class Hitbox extends Module {
		public Hitbox() {
			super("hitbox", "Hitbox", "Show hitboxes around entities", Category.VISUAL, false);
		}

		@Override
		public void tick() {
			try {
				if (!this.mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
					this.mc.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, DebugScreenEntryStatus.ALWAYS_ON);
				}
			} catch (RuntimeException ignored) {
			}
		}

		@Override
		protected void onDisable() {
			try {
				this.mc.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, DebugScreenEntryStatus.NEVER);
			} catch (RuntimeException ignored) {
			}
		}
	}

	// --------------------------------------------------------------- Block Overlay

	public static final class BlockOverlay extends Module {
		public final Setting.Color color;
		public final Setting.Num width;

		public BlockOverlay() {
			super("blockoverlay", "Block Overlay", "Change the outline around the block you look at", Category.VISUAL, false);
			this.color = this.add(new Setting.Color("color", "Outline Color", 0xFFFF8A3D));
			this.width = this.add(new Setting.Num("width", "Outline Width", 2.0, 1.0, 6.0, 0.5, "x"));
		}
	}

	// --------------------------------------------------------------- Nametags

	public static final class Nametags extends Module {
		public final Setting.Bool showOwn;

		public Nametags() {
			super("nametags", "Nametags", "Modify nametag behaviour", Category.VISUAL, false);
			this.showOwn = this.add(new Setting.Bool("showOwn", "Show Own Nametag", true));
		}
	}

	// --------------------------------------------------------------- Item Physic

	public static final class ItemPhysic extends Module {
		public ItemPhysic() {
			super("itemphysic", "Item Physic", "Dropped items lie flat instead of spinning", Category.VISUAL, false);
		}

		public void apply(PoseStack pose, float seed, AABB box, float minOffsetY) {
			double depth = box.maxZ - box.minZ;
			if (depth < 0.2) {
				pose.translate(0.0F, (float)(depth / 2.0) + 0.01F, 0.0F);
				pose.mulPose(Axis.XP.rotationDegrees(90.0F));
				pose.mulPose(Axis.ZP.rotation(seed));
			} else {
				pose.translate(0.0F, minOffsetY - 0.0625F, 0.0F);
				pose.mulPose(Axis.YP.rotation(seed));
			}
		}
	}

	// --------------------------------------------------------------- UHC Overlay

	public static final class UhcOverlay extends Module {
		public final Setting.Num scale;

		public UhcOverlay() {
			super("uhcoverlay", "UHC Overlay", "Make UHC items on the ground bigger", Category.VISUAL, false);
			this.scale = this.add(new Setting.Num("scale", "Item Scale", 1.75, 1.0, 3.0, 0.25, "x"));
		}

		public float scale(ItemStack stack) {
			if (stack.is(Items.GOLD_INGOT) || stack.is(Items.GOLD_NUGGET) || stack.is(Items.GOLDEN_APPLE)
				|| stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.PLAYER_HEAD) || stack.is(Items.GOLDEN_CARROT)) {
				return this.scale.asFloat();
			}
			return 1.0F;
		}
	}

	// --------------------------------------------------------------- Custom Fog

	public static final class CustomFog extends Module {
		public final Setting.Bool noDistanceFog;
		public final Setting.Bool noWorldFog;
		public final Setting.Bool clearWater;

		public CustomFog() {
			super("customfog", "Custom Fog", "Custom fog settings and clear water", Category.VISUAL, false);
			this.noDistanceFog = this.add(new Setting.Bool("noDistanceFog", "Remove Render Distance Fog", true));
			this.noWorldFog = this.add(new Setting.Bool("noWorldFog", "Remove Overworld/Nether Fog", false));
			this.clearWater = this.add(new Setting.Bool("clearWater", "Clear Water", true));
		}

		public void apply(FogData fog, FogType type) {
			if (this.noDistanceFog.on()) {
				fog.renderDistanceStart = Math.max(fog.renderDistanceStart, fog.renderDistanceEnd * 4F);
				fog.renderDistanceEnd = fog.renderDistanceStart + 1F;
			}
			if (type == FogType.WATER && this.clearWater.on()) {
				fog.environmentalStart = Math.max(fog.environmentalStart, 24F);
				fog.environmentalEnd = Math.max(fog.environmentalEnd, 192F);
			}
			if (type == FogType.ATMOSPHERIC && this.noWorldFog.on()) {
				fog.environmentalStart = Math.max(fog.environmentalStart, 4096F);
				fog.environmentalEnd = Math.max(fog.environmentalEnd, 8192F);
			}
		}
	}

	// --------------------------------------------------------------- Visuals

	/** Dawn's Visuals module: extra hit particles. */
	public static final class Visuals extends Module {
		public final Setting.Bool alwaysCrit;
		public final Setting.Bool alwaysSharp;
		public final Setting.Num multiplier;

		public Visuals() {
			super("visuals", "Visuals", "Extra hit particles on every attack", Category.VISUAL, false);
			this.alwaysCrit = this.add(new Setting.Bool("alwaysCrit", "Always Crit Particles", true));
			this.alwaysSharp = this.add(new Setting.Bool("alwaysSharp", "Always Sharpness Particles", false));
			this.multiplier = this.add(new Setting.Num("multiplier", "Multiplier", 1, 1, 5, 1, "x"));
		}

		public void onAttack(Entity target) {
			for (int i = 0; i < this.multiplier.asInt(); i++) {
				if (this.alwaysCrit.on()) {
					this.mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
				}
				if (this.alwaysSharp.on()) {
					this.mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
				}
			}
		}
	}

	// --------------------------------------------------------------- Hit Indicator

	public static final class HitIndicator extends Module {
		public final Setting.Color color;
		public final Setting.Bool directional;
		private long hitTime;
		private int lastHurtTime;
		private float angle = Float.NaN;

		public HitIndicator() {
			super("hitindicator", "Hit Indicator", "Flash the edge of the screen where damage came from", Category.VISUAL, false);
			this.color = this.add(new Setting.Color("color", "Color", 0xA0FF2020));
			this.directional = this.add(new Setting.Bool("directional", "Show Direction", true));
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			if (p.hurtTime > 0 && this.lastHurtTime == 0) {
				this.hitTime = System.currentTimeMillis();
				this.angle = Float.NaN;
				DamageSource src = p.getLastDamageSource();
				Vec3 from = src == null ? null : src.getSourcePosition();
				if (from != null) {
					double dx = from.x - p.getX();
					double dz = from.z - p.getZ();
					float yawTo = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
					this.angle = Mth.wrapDegrees(yawTo - p.getYRot());
				}
			}
			this.lastHurtTime = p.hurtTime;
		}

		@Override
		public void renderOverlay(GuiGraphicsExtractor g) {
			long age = System.currentTimeMillis() - this.hitTime;
			if (age > 700L) {
				return;
			}
			float fade = 1F - age / 700F;
			int baseA = this.color.argb() >>> 24;
			int rgb = this.color.argb() & 0xFFFFFF;
			int w = g.guiWidth();
			int h = g.guiHeight();
			int depth = Math.max(12, Math.min(w, h) / 10);
			boolean all = !this.directional.on() || Float.isNaN(this.angle);
			float a = this.angle;
			boolean front = all || Math.abs(a) <= 50F;
			boolean back = all || Math.abs(a) >= 130F;
			boolean right = all || (a > 40F && a < 140F);
			boolean left = all || (a < -40F && a > -140F);
			for (int i = 0; i < depth; i++) {
				int alpha = (int)(baseA * fade * (1F - i / (float)depth));
				int c = alpha << 24 | rgb;
				if (front) {
					g.fill(0, i, w, i + 1, c);
				}
				if (back) {
					g.fill(0, h - i - 1, w, h - i, c);
				}
				if (left) {
					g.fill(i, 0, i + 1, h, c);
				}
				if (right) {
					g.fill(w - i - 1, 0, w - i, h, c);
				}
			}
		}
	}
}

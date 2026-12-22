package chromium.render;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Chromium Client: smart entity culling (Oct 23).
 *
 * Skips drawing entities that are completely hidden behind solid blocks. From the camera, a few
 * lines are traced through the block grid to the middle, the top and the corners of each entity;
 * if any line gets through, the entity is drawn. Only full solid blocks block the view (glass,
 * leaves, fences, slabs, bars... never hide anything). An entity is hidden only after two blocked
 * checks in a row and shows again on the first clear one. Checks are spread over frames with a
 * small time budget, so the culling itself stays cheap on the browser's single thread.
 *
 * Hidden entities keep their name tag (drawn through walls like vanilla); their body, items,
 * shadow, fire and hitbox are skipped. Turn it off with localStorage
 * "_eaglercraftX.entityCulling" = "MA==" (base64 of "0").
 */
public final class SmartEntityCulling {

	private static final long BUDGET_NANOS = 1_500_000L; // max checking time per frame
	private static final double ALWAYS_SHOW_DIST_SQ = 4.0D * 4.0D;

	private static final class Entry {
		boolean hidden;
		byte blocked;
		long nextCheck;
		long lastUsed;
	}

	private static final Int2ObjectOpenHashMap<Entry> ENTRIES = new Int2ObjectOpenHashMap<>();
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

	private static long frame = 0L;
	private static long budgetEnd = 0L;
	private static long nextConfigCheck = 0L;
	private static boolean enabled = true;
	private static boolean active = false;
	private static ClientLevel lastLevel = null;
	private static double camX, camY, camZ;

	/** Entities hidden last frame (for debugging / F3). */
	public static int hiddenLastFrame = 0;
	private static int hiddenThisFrame = 0;

	private SmartEntityCulling() {
	}

	/** Called once per frame before entities are collected. */
	public static void beginFrame(double cameraX, double cameraY, double cameraZ) {
		++frame;
		hiddenLastFrame = hiddenThisFrame;
		hiddenThisFrame = 0;
		Minecraft mc = Minecraft.getInstance();
		if (frame >= nextConfigCheck) {
			nextConfigCheck = frame + 120L;
			enabled = readEnabled();
		}
		ClientLevel level = mc.level;
		if (level != lastLevel) {
			ENTRIES.clear();
			lastLevel = level;
		}
		camX = cameraX;
		camY = cameraY;
		camZ = cameraZ;
		Entity cameraEntity = mc.getCameraEntity();
		active = enabled && level != null && mc.player != null
				&& !(cameraEntity != null && cameraEntity.isSpectator())
				&& !occludes(level, floor(cameraX), floor(cameraY), floor(cameraZ));
		budgetEnd = net.minecraft.util.Util.getNanos() + BUDGET_NANOS;
		if ((frame & 255L) == 0L && !ENTRIES.isEmpty()) {
			ObjectIterator<Int2ObjectMap.Entry<Entry>> it = ENTRIES.int2ObjectEntrySet().fastIterator();
			while (it.hasNext()) {
				if (frame - it.next().getValue().lastUsed > 600L) {
					it.remove();
				}
			}
		}
	}

	/** True when the entity is completely behind solid blocks this frame. */
	public static boolean isHidden(Entity entity) {
		if (!active || entity == null || isAlwaysShown(entity)) {
			return false;
		}
		int id = entity.getId();
		Entry e = ENTRIES.get(id);
		if (e == null) {
			e = new Entry();
			e.nextCheck = frame;
			ENTRIES.put(id, e);
		}
		if (e.lastUsed != frame) {
			e.lastUsed = frame;
			if (frame >= e.nextCheck && net.minecraft.util.Util.getNanos() < budgetEnd) {
				AABB box = entity.getBoundingBox();
				if (canSee(box)) {
					e.blocked = 0;
					e.hidden = false;
				} else {
					if (e.blocked < 2) {
						++e.blocked;
					}
					e.hidden = e.blocked >= 2;
				}
				double cx = (box.minX + box.maxX) * 0.5D - camX;
				double cy = (box.minY + box.maxY) * 0.5D - camY;
				double cz = (box.minZ + box.maxZ) * 0.5D - camZ;
				double d = cx * cx + cy * cy + cz * cz;
				// near entities are checked more often; hidden ones often, so they come back fast
				long interval = e.hidden ? (d < 48.0D * 48.0D ? 2L : 3L)
						: (d < 24.0D * 24.0D ? 2L : (d < 48.0D * 48.0D ? 4L : 6L));
				e.nextCheck = frame + interval;
			}
			if (e.hidden) {
				++hiddenThisFrame;
			}
		}
		return e.hidden;
	}

	/** Whether a hidden entity may still get its name tag drawn through walls (like vanilla). */
	public static boolean mayHaveNameTag(Entity entity) {
		return entity instanceof Player || entity.hasCustomName();
	}

	private static boolean isAlwaysShown(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player || entity == mc.getCameraEntity() || entity == mc.crosshairPickEntity) {
			return true;
		}
		if (entity.isCurrentlyGlowing() || mc.shouldEntityAppearGlowing(entity)) {
			return true;
		}
		if (mc.player != null && (entity.hasPassenger(mc.player) || mc.player.getVehicle() == entity)) {
			return true;
		}
		if (entity instanceof EnderDragon || entity instanceof WitherBoss) {
			return true;
		}
		if (entity instanceof Display.TextDisplay) {
			return true; // holograms: some are meant to show through walls (their flags are private), never hide them
		}
		AABB box = entity.getBoundingBox();
		if (box.getXsize() > 6.0D || box.getYsize() > 6.0D || box.getZsize() > 6.0D) {
			return true;
		}
		double cx = Math.max(box.minX - camX, Math.max(0.0D, camX - box.maxX));
		double cy = Math.max(box.minY - camY, Math.max(0.0D, camY - box.maxY));
		double cz = Math.max(box.minZ - camZ, Math.max(0.0D, camZ - box.maxZ));
		return cx * cx + cy * cy + cz * cz < ALWAYS_SHOW_DIST_SQ;
	}

	/** Traces lines to the middle, the top and the 8 corners of the box; any clear line = visible. */
	private static boolean canSee(AABB box) {
		ClientLevel level = lastLevel;
		if (level == null) {
			return true;
		}
		double inX = (box.maxX - box.minX) * 0.1D;
		double inY = (box.maxY - box.minY) * 0.1D;
		double inZ = (box.maxZ - box.minZ) * 0.1D;
		double x0 = box.minX + inX, x1 = box.maxX - inX;
		double y0 = box.minY + inY, y1 = box.maxY - inY;
		double z0 = box.minZ + inZ, z1 = box.maxZ - inZ;
		double mx = (box.minX + box.maxX) * 0.5D;
		double my = (box.minY + box.maxY) * 0.5D;
		double mz = (box.minZ + box.maxZ) * 0.5D;
		if (rayClear(level, mx, my, mz) || rayClear(level, mx, y1, mz)) {
			return true;
		}
		return rayClear(level, x0, y1, z0) || rayClear(level, x1, y1, z1)
				|| rayClear(level, x1, y1, z0) || rayClear(level, x0, y1, z1)
				|| rayClear(level, x0, y0, z0) || rayClear(level, x1, y0, z1)
				|| rayClear(level, x1, y0, z0) || rayClear(level, x0, y0, z1);
	}

	/** Voxel walk (Amanatides-Woo) from the camera to the point; false if a solid block is in the way. */
	static boolean rayClear(ClientLevel level, double tx, double ty, double tz) {
		double sx = camX, sy = camY, sz = camZ;
		int x = floor(sx), y = floor(sy), z = floor(sz);
		int ex = floor(tx), ey = floor(ty), ez = floor(tz);
		double dx = tx - sx, dy = ty - sy, dz = tz - sz;
		int stepX = dx > 0.0D ? 1 : (dx < 0.0D ? -1 : 0);
		int stepY = dy > 0.0D ? 1 : (dy < 0.0D ? -1 : 0);
		int stepZ = dz > 0.0D ? 1 : (dz < 0.0D ? -1 : 0);
		double tDeltaX = stepX != 0 ? Math.abs(1.0D / dx) : Double.POSITIVE_INFINITY;
		double tDeltaY = stepY != 0 ? Math.abs(1.0D / dy) : Double.POSITIVE_INFINITY;
		double tDeltaZ = stepZ != 0 ? Math.abs(1.0D / dz) : Double.POSITIVE_INFINITY;
		double tMaxX = stepX > 0 ? (x + 1.0D - sx) / dx : (stepX < 0 ? (sx - x) / -dx : Double.POSITIVE_INFINITY);
		double tMaxY = stepY > 0 ? (y + 1.0D - sy) / dy : (stepY < 0 ? (sy - y) / -dy : Double.POSITIVE_INFINITY);
		double tMaxZ = stepZ > 0 ? (z + 1.0D - sz) / dz : (stepZ < 0 ? (sz - z) / -dz : Double.POSITIVE_INFINITY);
		int guard = Math.abs(ex - x) + Math.abs(ey - y) + Math.abs(ez - z) + 1;
		while (guard-- > 0) {
			if (x == ex && y == ey && z == ez) {
				return true;
			}
			if (tMaxX < tMaxY) {
				if (tMaxX < tMaxZ) {
					x += stepX;
					tMaxX += tDeltaX;
				} else {
					z += stepZ;
					tMaxZ += tDeltaZ;
				}
			} else if (tMaxY < tMaxZ) {
				y += stepY;
				tMaxY += tDeltaY;
			} else {
				z += stepZ;
				tMaxZ += tDeltaZ;
			}
			if (x == ex && y == ey && z == ez) {
				return true; // the entity's own block never hides it
			}
			if (occludes(level, x, y, z)) {
				return false;
			}
		}
		return true;
	}

	static boolean occludes(ClientLevel level, int x, int y, int z) {
		BlockState state = level.getBlockState(POS.set(x, y, z));
		return state.isSolidRender() && !(state.getBlock() instanceof LeavesBlock);
	}

	private static int floor(double v) {
		int i = (int) v;
		return v < i ? i - 1 : i;
	}

	private static boolean readEnabled() {
		try {
			byte[] b = EagRuntime.getStorage("entityCulling");
			return b == null || b.length == 0 || b[0] != (byte) '0';
		} catch (Throwable t) {
			return true;
		}
	}
}

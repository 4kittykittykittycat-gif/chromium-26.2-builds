package net.lunar.client.modules.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.module.TextHudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Second batch of Lunar HUD features. */
public final class MoreHudModules {
	private MoreHudModules() {
	}

	public static final class ViewAngles extends TextHudModule {
		public ViewAngles() {
			super("VIEW_ANGLES", "View Angles", "Shows your exact yaw and pitch.", false, 0.005f, 0.40f);
		}

		@Override
		protected String text() {
			if (mc.player == null) {
				return "Yaw: 0.0 Pitch: 0.0";
			}
			float yaw = ((mc.player.getYRot() % 360f) + 540f) % 360f - 180f;
			return "Yaw: " + one(yaw) + " Pitch: " + one(mc.player.getXRot());
		}

		private static String one(float v) {
			return Float.toString(Math.round(v * 10f) / 10f);
		}
	}

	/** Lunar's PVP_INFO: the health of the player or mob you last hit. */
	public static final class PvpInfo extends TextHudModule {
		public PvpInfo() {
			super("PVP_INFO", "PvP Info", "Shows the name and health of what you last hit.", false, 0.40f, 0.12f);
		}

		@Override
		protected String text() {
			Entity e = Lunar.combat().lastTarget();
			if (!(e instanceof LivingEntity living) || !living.isAlive()) {
				return "";
			}
			float hp = Math.round(living.getHealth() * 5f) / 10f;
			float max = Math.round(living.getMaxHealth() * 5f) / 10f;
			return living.getName().getString() + "  " + hp + " / " + max + " ❤";
		}

		@Override
		protected String sampleText() {
			return "Steve  7.5 / 10.0 ❤";
		}
	}

	/** Lunar's WAILA: what block or entity you are looking at. */
	public static final class Waila extends TextHudModule {
		private final BooleanSetting showCoords = add(new BooleanSetting("coords", "Show Block Position", false));

		public Waila() {
			super("WAILA", "WAILA", "Shows the block or entity you are looking at.", false, 0.42f, 0.04f);
		}

		@Override
		protected String text() {
			HitResult hit = mc.hitResult;
			if (hit == null || mc.level == null || hit.getType() == HitResult.Type.MISS) {
				return "";
			}
			if (hit instanceof BlockHitResult bh) {
				String name = mc.level.getBlockState(bh.getBlockPos()).getBlock().getName().getString();
				if (showCoords.get()) {
					var p = bh.getBlockPos();
					name += " (" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ")";
				}
				return name;
			}
			if (hit instanceof EntityHitResult eh) {
				return eh.getEntity().getName().getString();
			}
			return "";
		}

		@Override
		protected String sampleText() {
			return "Grass Block";
		}
	}

	/** Lunar's ITEM_TRACKER: popups when items enter or leave your inventory. */
	public static final class ItemTracker extends HudModule {
		private static final long SHOW_MS = 3000L;
		private final Map<String, Integer> last = new HashMap<>();
		private final List<String[]> popups = new ArrayList<>();
		private final List<Long> popupTimes = new ArrayList<>();
		private boolean primed;

		public ItemTracker() {
			super("ITEM_TRACKER", "Item Tracker", "Shows items you pick up or lose.", false, 0.80f, 0.45f);
		}

		@Override
		public void onTick() {
			if (mc.player == null) {
				primed = false;
				last.clear();
				return;
			}
			Map<String, Integer> now = new HashMap<>();
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				if (!s.isEmpty()) {
					now.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
				}
			}
			if (primed) {
				for (Map.Entry<String, Integer> e : now.entrySet()) {
					int diff = e.getValue() - last.getOrDefault(e.getKey(), 0);
					if (diff != 0) {
						push(e.getKey(), diff);
					}
				}
				for (Map.Entry<String, Integer> e : last.entrySet()) {
					if (!now.containsKey(e.getKey())) {
						push(e.getKey(), -e.getValue());
					}
				}
			}
			last.clear();
			last.putAll(now);
			primed = true;
			long cutoff = System.currentTimeMillis() - SHOW_MS;
			while (!popupTimes.isEmpty() && popupTimes.get(0) < cutoff) {
				popupTimes.remove(0);
				popups.remove(0);
			}
		}

		private void push(String name, int diff) {
			popups.add(new String[]{(diff > 0 ? "+" : "") + diff, name});
			popupTimes.add(System.currentTimeMillis());
			while (popups.size() > 6) {
				popups.remove(0);
				popupTimes.remove(0);
			}
		}

		@Override
		public int width() {
			return 110;
		}

		@Override
		public int height() {
			return 6 * 10;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			List<String[]> lines = popups;
			if (editing && lines.isEmpty()) {
				lines = List.of(new String[]{"+16", "Oak Planks"}, new String[]{"-1", "Ender Pearl"});
			}
			int y = 0;
			for (String[] l : lines) {
				int color = l[0].startsWith("+") ? 0xFF55FF55 : 0xFFFF5555;
				g.text(mc.font, l[0], 0, y, color, true);
				g.text(mc.font, l[1], mc.font.width(l[0]) + 4, y, 0xFFFFFFFF, true);
				y += 10;
			}
		}
	}

	/** Lunar's INVENTORY_HUD: your main inventory drawn on screen. */
	public static final class InventoryHud extends HudModule {
		private final BooleanSetting background = add(backgroundSetting());

		public InventoryHud() {
			super("INVENTORY_HUD", "Inventory HUD", "Shows your inventory (not the hotbar) on screen.", false, 0.35f, 0.80f);
		}

		@Override
		public int width() {
			return 9 * 18 + 4;
		}

		@Override
		public int height() {
			return 3 * 18 + 4;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			if (background.get()) {
				g.fill(0, 0, width(), height(), 0x6F000000);
			}
			if (mc.player == null) {
				return;
			}
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < 27; i++) {
				ItemStack s = inv.getItem(9 + i);
				if (s.isEmpty()) {
					continue;
				}
				int x = 2 + (i % 9) * 18 + 1;
				int y = 2 + (i / 9) * 18 + 1;
				g.item(s, x, y);
				if (s.getCount() > 1) {
					String c = Integer.toString(s.getCount());
					g.text(mc.font, c, x + 17 - mc.font.width(c), y + 9, 0xFFFFFFFF, true);
				}
			}
		}
	}

	/** Lunar's HEIGHT_LIMIT: warns when you get close to the build limit. */
	public static final class HeightLimit extends TextHudModule {
		private final NumberSetting warnAt = add(new NumberSetting("warnAt", "Warn Within (blocks)", 5, 1, 20, 1));

		public HeightLimit() {
			super("HEIGHT_LIMIT", "Height Limit", "Warns you when you are near the world's build limit.", false, 0.42f, 0.30f);
		}

		@Override
		protected String text() {
			if (mc.player == null || mc.level == null) {
				return "";
			}
			int top = mc.level.getMaxY();
			int left = top - (int) Math.floor(mc.player.getY());
			return left <= warnAt.getInt() ? "Height limit in " + Math.max(0, left) + " blocks" : "";
		}

		@Override
		protected String sampleText() {
			return "Height limit in 3 blocks";
		}
	}
}

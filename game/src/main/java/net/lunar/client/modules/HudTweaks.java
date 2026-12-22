package net.lunar.client.modules;

import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Lunar features that change or hide parts of the vanilla HUD and debug views. */
public final class HudTweaks {
	private HudTweaks() {
	}

	/** Base for Lunar's vanilla-HUD mods (Bossbar, Titles, Action Bar, Scoreboard). */
	public static class VanillaPart extends Module {
		private final BooleanSetting hide = add(new BooleanSetting("hide", "Hide", true));

		public VanillaPart(String id, String name, String description) {
			super(id, name, description, ModuleCategory.HUD, false);
		}

		public boolean hidden() {
			return isEnabled() && hide.get();
		}
	}

	/** Lunar's OVERLAY_MOD: remove screen overlays that block your view. */
	public static final class OverlayMod extends Module {
		public final BooleanSetting vignette = add(new BooleanSetting("vignette", "Hide Vignette", true));
		public final BooleanSetting portal = add(new BooleanSetting("portal", "Hide Portal Overlay", true));

		public OverlayMod() {
			super("OVERLAY_MOD", "Overlay Mod", "Hide the vignette and nether portal overlay.", ModuleCategory.VISUAL, false);
		}
	}

	/** Lunar's CROSSHAIR: a custom crosshair. */
	public static final class Crosshair extends Module {
		private final ModeSetting style = add(new ModeSetting("style", "Style", "Cross", "Cross", "Dot", "Cross + Dot", "Square", "T"));
		private final ColorSetting color = add(new ColorSetting("color", "Color", 0xFFFFFFFF));
		private final NumberSetting length = add(new NumberSetting("length", "Length", 4, 1, 15, 1));
		private final NumberSetting gap = add(new NumberSetting("gap", "Gap", 2, 0, 10, 1));
		private final NumberSetting thickness = add(new NumberSetting("thickness", "Thickness", 1, 1, 5, 1));
		private final BooleanSetting outline = add(new BooleanSetting("outline", "Outline", true));
		private final BooleanSetting thirdPerson = add(new BooleanSetting("thirdPerson", "Show In Third Person", false));

		public Crosshair() {
			super("CROSSHAIR", "Crosshair", "Replace the crosshair with your own shape and color.", ModuleCategory.PVP, false);
		}

		/** @return true when vanilla's crosshair must not draw. */
		public boolean render(GuiGraphicsExtractor g) {
			if (!thirdPerson.get() && !mc.options.getCameraType().isFirstPerson()) {
				return true;
			}
			int cx = g.guiWidth() / 2;
			int cy = g.guiHeight() / 2;
			int len = length.getInt();
			int gp = gap.getInt();
			int t = thickness.getInt();
			int c = color.get();
			int lo = -(t / 2);
			int hi = lo + t;
			boolean arms = !style.is("Dot") && !style.is("Square");
			if (arms) {
				boolean top = !style.is("T");
				bar(g, cx + lo, cy - gp - len, cx + hi, cy - gp, c, top);
				bar(g, cx + lo, cy + gp + 1, cx + hi, cy + gp + 1 + len, c, true);
				bar(g, cx - gp - len, cy + lo, cx - gp, cy + hi, c, true);
				bar(g, cx + gp + 1, cy + lo, cx + gp + 1 + len, cy + hi, c, true);
			}
			if (style.is("Dot") || style.is("Cross + Dot")) {
				bar(g, cx + lo, cy + lo, cx + hi, cy + hi, c, true);
			}
			if (style.is("Square")) {
				int r = gp + len;
				bar(g, cx - r, cy - r, cx + r + 1, cy - r + t, c, true);
				bar(g, cx - r, cy + r + 1 - t, cx + r + 1, cy + r + 1, c, true);
				bar(g, cx - r, cy - r, cx - r + t, cy + r + 1, c, true);
				bar(g, cx + r + 1 - t, cy - r, cx + r + 1, cy + r + 1, c, true);
			}
			return true;
		}

		private void bar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c, boolean draw) {
			if (!draw) {
				return;
			}
			if (outline.get()) {
				g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xC0000000);
			}
			g.fill(x0, y0, x1, y1, c);
		}
	}

	/** Base for debug-view toggles (Chunk Borders, Hitbox). */
	public static class DebugToggle extends Module {
		private final Identifier entry;

		public DebugToggle(String id, String name, String description, Identifier entry) {
			super(id, name, description, ModuleCategory.VISUAL, false);
			this.entry = entry;
		}

		@Override
		protected void onEnable() {
			mc.debugEntries.setStatus(entry, DebugScreenEntryStatus.ALWAYS_ON);
		}

		@Override
		protected void onDisable() {
			mc.debugEntries.setStatus(entry, DebugScreenEntryStatus.NEVER);
		}
	}

	public static final class ChunkBorders extends DebugToggle {
		public ChunkBorders() {
			super("CHUNK_BORDERS", "Chunk Borders", "Always show chunk borders.", DebugScreenEntries.CHUNK_BORDERS);
		}
	}

	public static final class Hitbox extends DebugToggle {
		public Hitbox() {
			super("HITBOX", "Hitbox", "Always show entity hitboxes.", DebugScreenEntries.ENTITY_HITBOXES);
		}
	}

	/** Lunar's MENU_BLUR: how strongly menus blur the world behind them. */
	public static final class MenuBlur extends Module {
		private final NumberSetting strength = add(new NumberSetting("strength", "Blur Strength", 5, 0, 10, 1));
		private int applied = -1;

		public MenuBlur() {
			super("MENU_BLUR", "Menu Blur", "Set how much menus blur the game behind them.", ModuleCategory.VISUAL, false);
		}

		@Override
		public void onTick() {
			int v = strength.getInt();
			if (v != applied) {
				mc.options.menuBackgroundBlurriness().set(v);
				applied = v;
			}
		}

		@Override
		protected void onDisable() {
			applied = -1;
		}
	}

	/** Lunar's ITEM_DROP_PROTECTION: stop accidental drops of valuable items. */
	public static final class ItemDropProtection extends Module {
		private final BooleanSetting enchanted = add(new BooleanSetting("enchanted", "Protect Enchanted Items", true));
		private final BooleanSetting doublePress = add(new BooleanSetting("double", "Drop On Double Press", true));
		private long lastAttempt;

		public ItemDropProtection() {
			super("ITEM_DROP_PROTECTION", "Item Drop Protection", "Prevents accidentally dropping enchanted items.", ModuleCategory.QOL, false);
		}

		/** @return true to block this drop. */
		public boolean block(ItemStack held) {
			if (held.isEmpty() || !(enchanted.get() && held.isEnchanted())) {
				return false;
			}
			long now = System.currentTimeMillis();
			if (doublePress.get() && now - lastAttempt < 500L) {
				lastAttempt = 0;
				return false;
			}
			lastAttempt = now;
			return true;
		}
	}
}

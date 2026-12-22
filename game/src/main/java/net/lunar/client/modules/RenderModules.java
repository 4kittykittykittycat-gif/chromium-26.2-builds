package net.lunar.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;
import net.lunar.client.setting.StringSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Batch 6: entity, item, sound and screen rendering features. */
public final class RenderModules {
	private RenderModules() {
	}

	/** Lunar's TNT_COUNTDOWN. */
	public static final class TntCountdown extends Module {
		public TntCountdown() {
			super("TNT_COUNTDOWN", "TNT Countdown", "Shows the fuse countdown above lit TNT.", ModuleCategory.VISUAL, false);
		}

		public Component tag(PrimedTnt tnt) {
			float secs = Math.max(0, tnt.getFuse()) / 20f;
			String c = secs > 2f ? "§a" : secs > 1f ? "§e" : "§c";
			return Component.literal(c + (Math.round(secs * 100f) / 100f) + "s");
		}
	}

	/** Lunar's PING_NAMETAG. */
	public static final class PingNametag extends Module {
		public PingNametag() {
			super("PING_NAMETAG", "Ping Nametag", "Adds each player's ping to their nametag.", ModuleCategory.VISUAL, false);
		}

		public Component apply(AbstractClientPlayer p, Component tag) {
			if (tag == null || mc.getConnection() == null) {
				return tag;
			}
			PlayerInfo info = mc.getConnection().getPlayerInfo(p.getUUID());
			if (info == null) {
				return tag;
			}
			int ms = info.getLatency();
			String c = ms < 80 ? "§a" : ms < 150 ? "§e" : "§c";
			return tag.copy().append(Component.literal(" " + c + ms + "ms"));
		}
	}

	/** Lunar's ITEM_PHYSICS, CUSTOM_DROPPED_ITEMS and 2D_ITEMS share the dropped item hook. */
	public static final class ItemPhysics extends Module {
		public ItemPhysics() {
			super("ITEM_PHYSICS", "Item Physics", "Dropped items lie flat on the ground instead of floating and spinning.", ModuleCategory.VISUAL, false);
		}
	}

	public static final class CustomDroppedItems extends Module {
		private final NumberSetting size = add(new NumberSetting("size", "Dropped Item Scale", 1.5, 0.5, 3.0, 0.1));

		public CustomDroppedItems() {
			super("CUSTOM_DROPPED_ITEMS", "Custom Dropped Items", "Make dropped items bigger or smaller.", ModuleCategory.VISUAL, false);
		}

		public float size() {
			return size.getFloat();
		}
	}

	public static final class TwoDItems extends Module {
		public TwoDItems() {
			super("2D_ITEMS", "2D Items", "Dropped items always face you, like flat sprites.", ModuleCategory.VISUAL, false);
		}
	}

	/** Lunar's SOUND_CHANGER: mute any sound by (part of) its name. */
	public static final class SoundChanger extends Module {
		private final StringSetting muted = add(new StringSetting("muted", "Muted Sounds (comma separated)", "ambient.cave, weather.rain", 400));
		private String cachedSource = null;
		private String[] parts = new String[0];

		public SoundChanger() {
			super("SOUND_CHANGER", "Sound Changer", "Mute any sound by typing part of its name, e.g. weather.rain.", ModuleCategory.QOL, false);
		}

		public boolean muted(SoundInstance sound) {
			String src = muted.get();
			if (!src.equals(cachedSource)) {
				cachedSource = src;
				String[] raw = src.split(",");
				parts = new String[raw.length];
				for (int i = 0; i < raw.length; i++) {
					parts[i] = raw[i].trim().toLowerCase();
				}
			}
			String id = sound.getIdentifier().toString();
			for (String p : parts) {
				if (!p.isEmpty() && id.contains(p)) {
					return true;
				}
			}
			return false;
		}
	}

	/** Lunar's HOTBAR_CUSTOMIZER: move and scale the hotbar. */
	public static final class HotbarCustomizer extends Module {
		private final NumberSetting offsetY = add(new NumberSetting("y", "Move Up (pixels)", 0, 0, 200, 2));
		private final NumberSetting offsetX = add(new NumberSetting("x", "Move Right (pixels)", 0, -300, 300, 2));
		private final NumberSetting scale = add(new NumberSetting("scale", "Scale", 1.0, 0.5, 1.5, 0.05));

		public HotbarCustomizer() {
			super("HOTBAR_CUSTOMIZER", "Hotbar Customizer", "Move and resize the hotbar.", ModuleCategory.HUD, false);
		}

		public void transform(GuiGraphicsExtractor g) {
			float s = scale.getFloat();
			float cx = g.guiWidth() / 2f;
			float bottom = g.guiHeight();
			g.pose().translate(offsetX.getFloat(), -offsetY.getFloat());
			g.pose().translate(cx, bottom);
			g.pose().scale(s, s);
			g.pose().translate(-cx, -bottom);
		}
	}

	/** Lunar's INVENTORY_MOD: inventory quality-of-life tweaks. */
	public static final class InventoryMod extends Module {
		public final BooleanSetting noBackground = add(new BooleanSetting("noBackground", "No Background Darkening", true));

		public InventoryMod() {
			super("INVENTORY_MOD", "Inventory Mod", "Inventory tweaks: no dark background behind inventories.", ModuleCategory.QOL, false);
		}
	}

	/** Lunar's SHIELDS: lower the shield in first person. */
	public static final class Shields extends Module {
		private final NumberSetting lower = add(new NumberSetting("lower", "Lower Shield By", 0.25, 0, 0.6, 0.05));

		public Shields() {
			super("SHIELDS", "Shields", "Lowers your shield in first person so it blocks less of the screen.", ModuleCategory.PVP, false);
		}

		public void apply(PoseStack pose, ItemStack held) {
			if (held.is(Items.SHIELD)) {
				pose.translate(0f, -lower.getFloat(), 0f);
			}
		}
	}

	/** Lunar's HELD_ITEM_ANIMATIONS: turn off the re-equip bob when switching items. */
	public static final class HeldItemAnimations extends Module {
		public HeldItemAnimations() {
			super("HELD_ITEM_ANIMATIONS", "Held Item Animations", "Removes the dip animation when you switch items.", ModuleCategory.VISUAL, false);
		}
	}

	/** Lunar's CONTAINER_ANIMATIONS: inventories zoom in when opened. */
	public static final class ContainerAnimations extends Module {
		private final NumberSetting duration = add(new NumberSetting("ms", "Duration (ms)", 150, 50, 500, 25));
		private Object lastScreen;
		private long openedAt;

		public ContainerAnimations() {
			super("CONTAINER_ANIMATIONS", "Container Animations", "Inventories and chests zoom in smoothly when opened.", ModuleCategory.VISUAL, false);
		}

		public void begin(GuiGraphicsExtractor g, Object screen) {
			if (screen != lastScreen) {
				lastScreen = screen;
				openedAt = System.currentTimeMillis();
			}
			float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / duration.getFloat());
			float ease = 1f - (1f - t) * (1f - t);
			float s = 0.85f + 0.15f * ease;
			float cx = g.guiWidth() / 2f;
			float cy = g.guiHeight() / 2f;
			g.pose().translate(cx, cy);
			g.pose().scale(s, s);
			g.pose().translate(-cx, -cy);
		}
	}

	/** Lunar's GUI_SCALE: a GUI scale of your own, separate from the vanilla setting. */
	public static final class GuiScale extends Module {
		private final NumberSetting scale = add(new NumberSetting("scale", "GUI Scale", 2, 1, 6, 1));
		private int previous = -1;
		private int applied = -1;

		public GuiScale() {
			super("GUI_SCALE", "GUI Scale", "Use your own GUI scale while this mod is on.", ModuleCategory.QOL, false);
		}

		@Override
		public void onTick() {
			if (previous < 0) {
				previous = mc.options.guiScale().get();
			}
			int v = scale.getInt();
			if (v != applied) {
				applied = v;
				mc.options.guiScale().set(v);
			}
		}

		@Override
		protected void onDisable() {
			if (previous >= 0) {
				mc.options.guiScale().set(previous);
			}
			previous = -1;
			applied = -1;
		}
	}

	/** Lunar's F3_DISPLAY: resize the F3 debug screen. */
	public static final class F3Display extends Module {
		private final NumberSetting scale = add(new NumberSetting("scale", "F3 Scale", 0.75, 0.5, 1.0, 0.05));

		public F3Display() {
			super("F3_DISPLAY", "F3 Display", "Shrink the F3 debug screen so it covers less of the game.", ModuleCategory.HUD, false);
		}

		public float scale() {
			return scale.getFloat();
		}
	}

	/** Shared helper for the dropped-item hook. */
	public static void transformDroppedItem(PoseStack pose, float spin, ItemPhysics physics, CustomDroppedItems custom, TwoDItems flat, float cameraYaw) {
		if (flat != null && flat.isEnabled()) {
			pose.mulPose(Axis.YP.rotation(-spin));
			pose.mulPose(Axis.YP.rotationDegrees(180f - cameraYaw));
		}
		if (physics != null && physics.isEnabled()) {
			pose.mulPose(Axis.XP.rotationDegrees(90f));
		}
		if (custom != null && custom.isEnabled()) {
			float s = custom.size();
			pose.scale(s, s, s);
		}
	}

	public static boolean isTnt(Entity e) {
		return e instanceof PrimedTnt;
	}
}

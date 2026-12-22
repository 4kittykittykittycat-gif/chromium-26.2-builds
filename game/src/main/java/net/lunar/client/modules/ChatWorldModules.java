package net.lunar.client.modules;

import java.util.Date;
import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.lunar.client.setting.NumberSetting;
import net.lunar.client.setting.StringSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.json.JSONObject;

/** Chat, tab, nametag, world-render and inventory features (batch 5). */
public final class ChatWorldModules {
	private ChatWorldModules() {
	}

	/** Lunar's CHAT: timestamps on chat messages. */
	public static final class Chat extends Module {
		private final BooleanSetting timestamps = add(new BooleanSetting("timestamps", "Timestamps", true));
		private final BooleanSetting seconds = add(new BooleanSetting("seconds", "Timestamp Seconds", false));

		public Chat() {
			super("CHAT", "Chat", "Adds timestamps to chat messages.", ModuleCategory.QOL, false);
		}

		@SuppressWarnings("deprecation")
		public Component apply(Component msg) {
			if (!timestamps.get()) {
				return msg;
			}
			Date d = new Date();
			String t = pad(d.getHours()) + ":" + pad(d.getMinutes()) + (seconds.get() ? ":" + pad(d.getSeconds()) : "");
			return Component.literal("§7[" + t + "] §r").append(msg);
		}

		private static String pad(int v) {
			return v < 10 ? "0" + v : Integer.toString(v);
		}
	}

	/** Lunar's NICK_HIDER: replace your name in chat with a nickname. */
	public static final class NickHider extends Module {
		private final StringSetting nick = add(new StringSetting("nick", "Nickname", "You", 16));

		public NickHider() {
			super("NICK_HIDER", "Nick Hider", "Replaces your username in chat with a nickname you choose (removes colours on those lines).", ModuleCategory.QOL, false);
		}

		public Component apply(Component msg) {
			if (mc.player == null) {
				return msg;
			}
			String name = mc.player.getGameProfile().name();
			String text = msg.getString();
			if (name == null || name.isEmpty() || !text.contains(name)) {
				return msg;
			}
			return Component.literal(text.replace(name, nick.get()));
		}
	}

	/** Lunar's AUTO_TEXT_ACTIONS: reply automatically when a chat line matches. */
	public static final class AutoTextActions extends Module {
		private final StringSetting trigger = add(new StringSetting("trigger", "When Chat Contains", "won the game", 64));
		private final StringSetting reply = add(new StringSetting("reply", "Send", "gg", 100));
		private long lastSent;

		public AutoTextActions() {
			super("AUTO_TEXT_ACTIONS", "Auto Text Actions", "Sends a message when a chat line contains your trigger text (e.g. auto gg).", ModuleCategory.QOL, false);
		}

		public void onChat(Component msg) {
			String t = trigger.get().trim();
			if (t.isEmpty() || reply.get().isEmpty() || mc.getConnection() == null) {
				return;
			}
			String text = msg.getString();
			if (mc.player != null && text.contains("<" + mc.player.getGameProfile().name() + ">")) {
				return; // never react to your own messages
			}
			long now = System.currentTimeMillis();
			if (now - lastSent > 10000L && text.toLowerCase().contains(t.toLowerCase())) {
				lastSent = now;
				AutoTextHotkey.send(mc, reply.get());
			}
		}
	}

	/** Lunar's AUTO_TEXT_HOTKEY: bind messages or commands to keys. */
	public static final class AutoTextHotkey extends Module {
		private final StringSetting text1 = add(new StringSetting("text1", "Hotkey 1 Message", "/lobby", 100));
		private final StringSetting text2 = add(new StringSetting("text2", "Hotkey 2 Message", "gg", 100));
		private final StringSetting text3 = add(new StringSetting("text3", "Hotkey 3 Message", "", 100));

		public AutoTextHotkey() {
			super("AUTO_TEXT_HOTKEY", "Auto Text Hotkey", "Bind chat messages or commands to keys (set the keys under Controls).", ModuleCategory.QOL, false);
		}

		@Override
		public void onTick() {
			while (Lunar.keys().autoText1.consumeClick()) {
				send(mc, text1.get());
			}
			while (Lunar.keys().autoText2.consumeClick()) {
				send(mc, text2.get());
			}
			while (Lunar.keys().autoText3.consumeClick()) {
				send(mc, text3.get());
			}
		}

		static void send(net.minecraft.client.Minecraft mc, String text) {
			if (text == null || text.isBlank() || mc.getConnection() == null) {
				return;
			}
			if (text.startsWith("/")) {
				mc.getConnection().sendCommand(text.substring(1));
			} else {
				mc.getConnection().sendChat(text);
			}
		}
	}

	/** Lunar's STICKY_NOTES: a note pinned to your HUD. */
	public static final class StickyNotes extends HudModule {
		private final StringSetting note = add(new StringSetting("note", "Note", "Remember to vote!", 120));
		private final ColorSetting color = add(new ColorSetting("color", "Note Color", 0xFFFFFF55));

		public StickyNotes() {
			super("STICKY_NOTES", "Sticky Notes", "Pin a short note to your screen.", false, 0.75f, 0.10f);
		}

		@Override
		public int width() {
			return Math.max(60, Math.min(160, mc.font.width(note.get()) + 10));
		}

		@Override
		public int height() {
			return mc.font.wordWrapHeight(Component.literal(note.get()), width() - 10) + 10;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			int w = width();
			int h = height();
			g.fill(0, 0, w, h, (color.get() & 0x00FFFFFF) | 0x50000000);
			g.fill(0, 0, w, 2, color.get());
			g.textWithWordWrap(mc.font, Component.literal(note.get()), 5, 6, w - 10, 0xFFFFFFFF, true);
		}
	}

	/** Lunar's TAB: exact ping numbers instead of signal bars. */
	public static final class Tab extends Module {
		public Tab() {
			super("TAB", "Tab", "Shows ping numbers in the player list instead of bars.", ModuleCategory.HUD, false);
		}

		public void renderPing(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, PlayerInfo info) {
			int ms = info.getLatency();
			int c = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFFF55 : ms < 250 ? 0xFFFFAA00 : 0xFFFF5555;
			String s = Integer.toString(ms);
			g.pose().pushMatrix();
			g.pose().translate(xo + slotWidth - 1 - mc.font.width(s) * 0.75f, yo + 1.5f);
			g.pose().scale(0.75f, 0.75f);
			g.text(mc.font, s, 0, 0, c, true);
			g.pose().popMatrix();
		}
	}

	/** Lunar's NAMETAG: see your own nametag in third person. */
	public static final class Nametag extends Module {
		public Nametag() {
			super("NAMETAG", "Nametag", "Shows your own nametag in third person.", ModuleCategory.VISUAL, false);
		}

		public boolean showOwn(Entity e) {
			return e == mc.player && !mc.options.getCameraType().isFirstPerson();
		}
	}

	/** Lunar's BLOCK_OUTLINE: recolour the outline of the block you look at. */
	public static final class BlockOutline extends Module {
		private final ColorSetting color = add(new ColorSetting("color", "Outline Color", 0xFFFFFFFF));
		private final NumberSetting opacity = add(new NumberSetting("opacity", "Opacity (%)", 60, 10, 100, 10));

		public BlockOutline() {
			super("BLOCK_OUTLINE", "Block Outline", "Change the color of the block selection outline.", ModuleCategory.VISUAL, false);
		}

		public int color() {
			return color.withAlpha((int) Math.round(opacity.get() * 2.55));
		}
	}

	/** Lunar's FOG: remove the render-distance fog. */
	public static final class Fog extends Module {
		public Fog() {
			super("FOG", "Fog", "Removes the fog at the edge of your render distance.", ModuleCategory.VISUAL, false);
		}

		public void apply(net.minecraft.client.renderer.fog.FogData fog) {
			fog.renderDistanceStart = 1.0e6f;
			fog.renderDistanceEnd = 1.0e6f + 1f;
		}
	}

	/** Lunar's CUSTOM_HELD_ITEMS: move and resize the item in your hand. */
	public static final class CustomHeldItems extends Module {
		private final NumberSetting x = add(new NumberSetting("x", "X Offset", 0, -1, 1, 0.05));
		private final NumberSetting y = add(new NumberSetting("y", "Y Offset", 0, -1, 1, 0.05));
		private final NumberSetting z = add(new NumberSetting("z", "Z Offset", 0, -1, 1, 0.05));
		private final NumberSetting size = add(new NumberSetting("size", "Scale", 1, 0.3, 1.5, 0.05));

		public CustomHeldItems() {
			super("CUSTOM_HELD_ITEMS", "Custom Held Items", "Move and resize the item held in first person.", ModuleCategory.VISUAL, false);
		}

		public void apply(com.mojang.blaze3d.vertex.PoseStack pose, boolean mainHand) {
			float side = mainHand ? 1f : -1f;
			pose.translate(x.getFloat() * side, y.getFloat(), z.getFloat());
			float s = size.getFloat();
			pose.scale(s, s, s);
		}
	}

	/** Lunar's HIT_COLOR (partial): turn the red damage flash off. */
	public static final class HitColor extends Module {
		public HitColor() {
			super("HIT_COLOR", "Hit Color", "Turns off the red flash on entities that take damage.", ModuleCategory.PVP, false);
		}
	}

	/** Lunar's MOB_SIZE: draw mobs (not players) bigger or smaller. */
	public static final class MobSize extends Module {
		private final NumberSetting size = add(new NumberSetting("size", "Mob Scale", 1.0, 0.3, 2.0, 0.1));

		public MobSize() {
			super("MOB_SIZE", "Mob Size", "Draw mobs bigger or smaller (players are unchanged).", ModuleCategory.VISUAL, false);
		}

		public float scale() {
			return size.getFloat();
		}
	}

	/** Lunar's INVENTORY_SEARCH: a search box that dims non-matching slots. */
	public static final class InventorySearch extends Module {
		private String query = "";

		public InventorySearch() {
			super("INVENTORY_SEARCH", "Inventory Search", "Adds a search box to inventories; non-matching items are dimmed.", ModuleCategory.QOL, false);
		}

		public void setQuery(String q) {
			query = q == null ? "" : q.trim().toLowerCase();
		}

		public String query() {
			return query;
		}

		public boolean matches(ItemStack s) {
			return query.isEmpty() || (!s.isEmpty() && s.getHoverName().getString().toLowerCase().contains(query));
		}
	}

	/** Lunar's SLOT_LOCKING: lock inventory slots so items can't be moved or dropped. */
	public static final class SlotLocking extends Module {
		private long lockedMask;

		public SlotLocking() {
			super("SLOT_LOCKING", "Slot Locking", "Hover a slot and press the Lock Slot key to lock it.", ModuleCategory.QOL, false);
		}

		private static int index(Slot slot) {
			if (slot == null || !(slot.container instanceof Inventory)) {
				return -1;
			}
			int i = slot.getContainerSlot();
			return i >= 0 && i < 63 ? i : -1;
		}

		public boolean locked(Slot slot) {
			int i = index(slot);
			return i >= 0 && (lockedMask & (1L << i)) != 0;
		}

		public boolean onKey(KeyEvent event, Slot hovered) {
			if (!Lunar.keys().lockSlot.matches(event)) {
				return false;
			}
			int i = index(hovered);
			if (i < 0) {
				return false;
			}
			lockedMask ^= 1L << i;
			Lunar.config().markDirty();
			return true;
		}

		@Override
		public JSONObject save() {
			JSONObject o = super.save();
			o.put("locked", lockedMask);
			return o;
		}

		@Override
		public void load(JSONObject in) {
			lockedMask = in.optLong("locked", 0L);
			super.load(in);
		}
	}
}

package gg.dawn.eagler.modules;

import com.mojang.blaze3d.platform.InputConstants;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Dawn's interface tweaks: chat, scoreboard, titles, tab list, tooltips, screens. */
public final class InterfaceModules {
	private InterfaceModules() {
	}

	// --------------------------------------------------------------- Custom Chat

	public static final class CustomChat extends Module {
		public final Setting.Bool timestamps;
		public final Setting.Bool twelveHour;
		public final Setting.Mode timestampColor;
		private SimpleDateFormat format;
		private boolean formatTwelve;

		public CustomChat() {
			super("customchat", "Custom Chat", "Timestamps and other chat display tweaks", Category.UTILITY, false);
			this.timestamps = this.add(new Setting.Bool("timestamps", "Timestamps", true));
			this.twelveHour = this.add(new Setting.Bool("twelveHour", "12 Hour Timestamps", false));
			this.timestampColor = this.add(new Setting.Mode("timestampColor", "Timestamp Color", 0, "Gray", "Dark Gray", "Gold", "Aqua"));
		}

		public Component apply(Component message) {
			if (!this.timestamps.on()) {
				return message;
			}
			if (this.format == null || this.formatTwelve != this.twelveHour.on()) {
				this.formatTwelve = this.twelveHour.on();
				this.format = new SimpleDateFormat(this.formatTwelve ? "h:mm a" : "HH:mm");
			}
			String stamp;
			try {
				stamp = this.format.format(new Date());
			} catch (RuntimeException e) {
				return message;
			}
			ChatFormatting[] colors = {ChatFormatting.GRAY, ChatFormatting.DARK_GRAY, ChatFormatting.GOLD, ChatFormatting.AQUA};
			return Component.literal("[" + stamp + "] ").withStyle(colors[this.timestampColor.get()]).append(message);
		}
	}

	// --------------------------------------------------------------- Chat Options

	public static final class ChatOptions extends Module {
		public final Setting.Bool hideJoinLeave;
		public final Setting.Bool antiSpam;
		public final Setting.Num history;
		private String lastText = "";
		private long lastTime;

		public ChatOptions() {
			super("chatoptions", "Chat Options", "Hide spam and keep more chat history", Category.UTILITY, false);
			this.hideJoinLeave = this.add(new Setting.Bool("hideJoinLeave", "Hide Join/Leave Messages", false));
			this.antiSpam = this.add(new Setting.Bool("antiSpam", "Hide Repeated Messages", true));
			this.history = this.add(new Setting.Num("history", "Chat History Lines", 500, 100, 2000, 100));
		}

		/** Returns false to drop the message. */
		public boolean allow(Component message) {
			if (this.hideJoinLeave.on() && message.getContents() instanceof TranslatableContents tc) {
				String key = tc.getKey();
				if (key.startsWith("multiplayer.player.joined") || key.equals("multiplayer.player.left")) {
					return false;
				}
			}
			if (this.antiSpam.on()) {
				String text = message.getString();
				long now = System.currentTimeMillis();
				if (text.equals(this.lastText) && now - this.lastTime < 3000L) {
					this.lastTime = now;
					return false;
				}
				this.lastText = text;
				this.lastTime = now;
			}
			return true;
		}
	}

	// --------------------------------------------------------------- Scoreboard

	public static final class Scoreboard extends Module {
		public final Setting.Bool hide;
		public final Setting.Bool hideNumbers;
		public final Setting.Num scale;

		public Scoreboard() {
			super("scoreboard", "Scoreboard", "Hide or resize the sidebar scoreboard", Category.HUD, false);
			this.hide = this.add(new Setting.Bool("hide", "Hide Scoreboard", false));
			this.hideNumbers = this.add(new Setting.Bool("hideNumbers", "Hide Red Numbers", true));
			this.scale = this.add(new Setting.Num("scale", "Scale", 1.0, 0.5, 1.5, 0.05, "x"));
		}
	}

	// --------------------------------------------------------------- Boss Bar

	public static final class BossBar extends Module {
		public BossBar() {
			super("bossbar", "Boss Bar", "Hide the boss health bar", Category.HUD, false);
		}
	}

	// --------------------------------------------------------------- Title Tweaker

	public static final class TitleTweaker extends Module {
		public final Setting.Bool hide;
		public final Setting.Num scale;

		public TitleTweaker() {
			super("titletweaker", "Title Tweaker", "Resize or hide on-screen titles", Category.HUD, false);
			this.hide = this.add(new Setting.Bool("hide", "Hide Titles", false));
			this.scale = this.add(new Setting.Num("scale", "Title Scale", 0.6, 0.25, 1.5, 0.05, "x"));
		}
	}

	// --------------------------------------------------------------- Tablist

	public static final class Tablist extends Module {
		public final Setting.Bool numericPing;
		public final Setting.Bool hideHeader;
		public final Setting.Bool hideFooter;

		public Tablist() {
			super("tablist", "Tablist", "Show ping as numbers and hide the header/footer", Category.HUD, false);
			this.numericPing = this.add(new Setting.Bool("numericPing", "Show Ping Numbers", true));
			this.hideHeader = this.add(new Setting.Bool("hideHeader", "Hide Header", false));
			this.hideFooter = this.add(new Setting.Bool("hideFooter", "Hide Footer", false));
		}

		public boolean renderPing(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, int latency) {
			if (!this.numericPing.on()) {
				return false;
			}
			int color = latency < 0 ? 0xFFAAAAAA : latency < 100 ? 0xFF55FF55 : latency < 200 ? 0xFFFFFF55 : latency < 400 ? 0xFFFFAA00 : 0xFFFF5555;
			String text = latency < 0 ? "?" : Integer.toString(Math.min(latency, 9999));
			float s = 0.75F;
			int w = this.mc.font.width(text);
			g.pose().pushMatrix();
			g.pose().translate(xo + slotWidth - 1 - w * s, yo + 1);
			g.pose().scale(s, s);
			g.text(this.mc.font, text, 0, 0, color, true);
			g.pose().popMatrix();
			return true;
		}
	}

	// --------------------------------------------------------------- Tooltips

	public static final class Tooltips extends Module {
		public final Setting.Bool durability;
		public final Setting.Bool itemId;

		public Tooltips() {
			super("tooltips", "Tooltips", "Show durability and item IDs in tooltips", Category.UTILITY, false);
			this.durability = this.add(new Setting.Bool("durability", "Show Durability", true));
			this.itemId = this.add(new Setting.Bool("itemId", "Show Item ID", false));
		}

		public void apply(ItemStack stack, List<Component> lines) {
			if (this.durability.on() && stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				lines.add(Component.literal("Durability: " + left + " / " + stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
			}
			if (this.itemId.on() && !this.mc.options.advancedItemTooltips) {
				lines.add(Component.literal(stack.typeHolder().getRegisteredName()).withStyle(ChatFormatting.DARK_GRAY));
			}
		}
	}

	// --------------------------------------------------------------- Saturation

	public static final class Saturation extends Module {
		public Saturation() {
			super("saturation", "Saturation", "Show hunger and saturation values on food", Category.UTILITY, false);
		}

		public void apply(ItemStack stack, List<Component> lines) {
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food != null) {
				lines.add(Component.literal("Hunger: " + food.nutrition() + "  Saturation: " + HudModules.oneDecimal(food.saturation()))
					.withStyle(ChatFormatting.GOLD));
			}
		}
	}

	// --------------------------------------------------------------- Shulker Tooltips

	public static final class ShulkerTooltips extends Module {
		public ShulkerTooltips() {
			super("shulkertooltips", "Shulker Tooltips", "See everything inside shulker boxes (hold Shift)", Category.UTILITY, false);
		}

		public void apply(ItemStack stack, List<Component> lines) {
			ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
			if (contents == null) {
				return;
			}
			boolean shift;
			try {
				shift = InputConstants.isKeyDown(this.mc.getWindow(), 340) || InputConstants.isKeyDown(this.mc.getWindow(), 344);
			} catch (RuntimeException e) {
				shift = false;
			}
			List<ItemStack> items = new ArrayList<>();
			contents.nonEmptyItemCopyStream().forEach(items::add);
			if (items.isEmpty()) {
				return;
			}
			if (!shift) {
				lines.add(Component.literal("Hold Shift to see all " + items.size() + " stacks").withStyle(ChatFormatting.DARK_GRAY));
				return;
			}
			lines.add(Component.literal("Contents:").withStyle(ChatFormatting.GOLD));
			for (ItemStack s : items) {
				lines.add(Component.literal(" " + s.getCount() + "x ").withStyle(ChatFormatting.GRAY).append(s.getHoverName()));
			}
		}
	}

	// --------------------------------------------------------------- Inventory

	public static final class Inventory extends Module {
		public final Setting.Bool hideInventoryEffects;
		public final Setting.Bool hideHudEffects;

		public Inventory() {
			super("inventory", "Inventory", "Inventory and potion effect display options", Category.UTILITY, false);
			this.hideInventoryEffects = this.add(new Setting.Bool("hideInventoryEffects", "Hide Effects In Inventory", true));
			this.hideHudEffects = this.add(new Setting.Bool("hideHudEffects", "Hide Vanilla HUD Effects", false));
		}
	}

	// --------------------------------------------------------------- Horses

	public static final class Horses extends Module {
		public Horses() {
			super("horses", "Horses", "Show speed, jump and health stats for horses", Category.UTILITY, false);
		}

		private static double jumpHeight(double strength) {
			double v = strength;
			double h = 0.0;
			while (v > 0.0) {
				h += v;
				v = (v - 0.08) * 0.98;
			}
			return h;
		}

		public void render(GuiGraphicsExtractor g, LivingEntity mount, int left, int top, int imageWidth) {
			double speed = mount.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16;
			double jump = jumpHeight(mount.getAttributeValue(Attributes.JUMP_STRENGTH));
			double health = mount.getAttributeValue(Attributes.MAX_HEALTH);
			String[] lines = {
				"Speed: " + HudModules.oneDecimal(speed) + " b/s",
				"Jump: " + HudModules.oneDecimal(jump) + " blocks",
				"Health: " + HudModules.oneDecimal(health / 2.0) + " hearts"
			};
			int w = 0;
			for (String s : lines) {
				w = Math.max(w, this.mc.font.width(s));
			}
			int x = left + imageWidth + 4;
			int y = top;
			g.fill(x, y, x + w + 8, y + lines.length * 10 + 6, 0xC0000000);
			for (int i = 0; i < lines.length; i++) {
				g.text(this.mc.font, lines[i], x + 4, y + 4 + i * 10, 0xFFFFFFFF, true);
			}
		}
	}
}

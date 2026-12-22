package gg.dawn.eagler.modules;

import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Dawn gameplay helpers. */
public final class GameplayModules {
	private GameplayModules() {
	}

	// --------------------------------------------------------------- Totem

	public static final class Totem extends Module {
		public final Setting.Bool announceOthers;
		public final Setting.Bool announceSelf;
		private final Map<UUID, Integer> pops = new HashMap<>();
		private ClientLevel level;

		public Totem() {
			super("totem", "Totem", "Count and announce totem pops", Category.PVP, false);
			this.announceOthers = this.add(new Setting.Bool("announceOthers", "Announce Other Players", true));
			this.announceSelf = this.add(new Setting.Bool("announceSelf", "Announce Your Own Pops", true));
		}

		@Override
		public void tick() {
			if (this.mc.level != this.level) {
				this.level = this.mc.level;
				this.pops.clear();
			}
		}

		public void onPop(Entity entity) {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			int count = this.pops.getOrDefault(entity.getUUID(), 0) + 1;
			this.pops.put(entity.getUUID(), count);
			boolean self = entity == p;
			if (self ? !this.announceSelf.on() : !this.announceOthers.on()) {
				return;
			}
			String who = self ? "You" : entity.getName().getString();
			p.sendSystemMessage(Component.literal("[Dawn] ").withStyle(ChatFormatting.GOLD)
				.append(Component.literal(who + (self ? " popped" : " popped") + " a totem (" + count + ")").withStyle(ChatFormatting.YELLOW)));
		}
	}

	// --------------------------------------------------------------- Drop Prevention

	public static final class DropPrevention extends Module {
		public final Setting.Bool swords;
		public final Setting.Bool enchanted;
		public final Setting.Bool fullStacks;

		public DropPrevention() {
			super("dropprevention", "Drop Prevention", "Stop you from dropping important items", Category.PVP, false);
			this.swords = this.add(new Setting.Bool("swords", "Protect Swords & Axes", true));
			this.enchanted = this.add(new Setting.Bool("enchanted", "Protect Enchanted Items", true));
			this.fullStacks = this.add(new Setting.Bool("fullStacks", "Block Dropping Whole Stacks", false));
		}

		public boolean allow(ItemStack stack, boolean all) {
			if (stack.isEmpty()) {
				return true;
			}
			boolean blocked = this.swords.on() && (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES))
				|| this.enchanted.on() && stack.isEnchanted()
				|| this.fullStacks.on() && all;
			if (blocked) {
				this.mc.gui.hud.setOverlayMessage(Component.literal("Dawn: drop blocked by Drop Prevention").withStyle(ChatFormatting.RED), false);
			}
			return !blocked;
		}
	}

	// --------------------------------------------------------------- Reconnect

	public static final class Reconnect extends Module {
		public final Setting.Bool auto;
		public final Setting.Num delay;
		private ServerData last;
		private DisconnectedScreen seen;
		private long seenAt;

		public Reconnect() {
			super("reconnect", "Reconnect", "Reconnect button and auto reconnect", Category.UTILITY, true);
			this.auto = this.add(new Setting.Bool("auto", "Auto Reconnect", false));
			this.delay = this.add(new Setting.Num("delay", "Auto Reconnect Delay", 5, 1, 30, 1, "s"));
		}

		public ServerData target() {
			return this.last;
		}

		@Override
		public void tick() {
			ServerData current = this.mc.getCurrentServer();
			if (current != null && current.ip != null && !current.ip.isEmpty()) {
				this.last = current;
			}
			if (this.mc.gui.screen() instanceof DisconnectedScreen screen && this.last != null && this.auto.on()) {
				if (screen != this.seen) {
					this.seen = screen;
					this.seenAt = System.currentTimeMillis();
				} else if (System.currentTimeMillis() - this.seenAt > this.delay.asInt() * 1000L) {
					this.seen = null;
					this.connect();
				}
			}
		}

		public void connect() {
			ServerData data = this.last;
			if (data == null) {
				return;
			}
			ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), this.mc, ServerAddress.parseString(data.ip), data, false, null);
		}
	}

	// --------------------------------------------------------------- Hypixel

	public static final class Hypixel extends Module {
		private static final String[] END_TRIGGERS = {
			"1st Killer -", "1st Place -", "Winner:", "Winners:", "WINNER!", "Winning Team:", "Reward Summary", "won the game", "Top Survivors"
		};
		public final Setting.Bool autoGg;
		public final Setting.Mode message;
		private long lastGg;
		private long pendingAt;

		public Hypixel() {
			super("hypixel", "Hypixel", "Auto GG at the end of a game", Category.UTILITY, false);
			this.autoGg = this.add(new Setting.Bool("autoGg", "Auto GG", true));
			this.message = this.add(new Setting.Mode("message", "GG Message", 0, "gg", "GG", "Good game", "gg wp"));
		}

		public void onChat(String text) {
			if (!this.autoGg.on()) {
				return;
			}
			for (String t : END_TRIGGERS) {
				if (text.contains(t)) {
					long now = System.currentTimeMillis();
					if (now - this.lastGg > 10000L && this.pendingAt == 0L) {
						this.pendingAt = now + 1200L;
					}
					return;
				}
			}
		}

		@Override
		public void tick() {
			if (this.pendingAt != 0L && System.currentTimeMillis() >= this.pendingAt) {
				this.pendingAt = 0L;
				this.lastGg = System.currentTimeMillis();
				if (this.mc.getConnection() != null) {
					this.mc.getConnection().sendChat(this.message.mode());
				}
			}
		}
	}
}

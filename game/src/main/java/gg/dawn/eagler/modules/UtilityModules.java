package gg.dawn.eagler.modules;

import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Smaller Dawn quality-of-life modules. */
public final class UtilityModules {
	private UtilityModules() {
	}

	// --------------------------------------------------------------- Death Info

	public static final class DeathInfo extends Module {
		private boolean wasDead;

		public DeathInfo() {
			super("deathinfo", "Death Info", "Tell you where you died", Category.UTILITY, true);
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				this.wasDead = false;
				return;
			}
			boolean dead = p.isDeadOrDying();
			if (dead && !this.wasDead) {
				String where = "X " + (long)Math.floor(p.getX()) + ", Y " + (long)Math.floor(p.getY()) + ", Z " + (long)Math.floor(p.getZ());
				String dim = this.mc.level == null ? "" : " in " + this.mc.level.dimension().identifier().getPath().replace('_', ' ');
				p.sendSystemMessage(
					Component.literal("[Dawn] ").withStyle(ChatFormatting.GOLD)
						.append(Component.literal("You died at " + where + dim).withStyle(ChatFormatting.WHITE))
				);
			}
			this.wasDead = dead;
		}
	}

	// --------------------------------------------------------------- Auto Text

	/** Dawn's Auto Text: send a preset chat line with a hotkey. */
	public static final class AutoText extends Module {
		private static final String[] MESSAGES = {"gg", "gf", "glhf", "wp", "/l", "/hub", "/lobby", "/spawn"};
		public final Setting.Key key1;
		public final Setting.Mode message1;
		public final Setting.Key key2;
		public final Setting.Mode message2;
		public final Setting.Key key3;
		public final Setting.Mode message3;
		private long lastSent;

		public AutoText() {
			super("autotext", "Auto Text", "Send common chat messages with a hotkey", Category.UTILITY, false);
			this.key1 = this.add(new Setting.Key("key1", "Hotkey 1", -1));
			this.message1 = this.add(new Setting.Mode("message1", "Message 1", 0, MESSAGES));
			this.key2 = this.add(new Setting.Key("key2", "Hotkey 2", -1));
			this.message2 = this.add(new Setting.Mode("message2", "Message 2", 2, MESSAGES));
			this.key3 = this.add(new Setting.Key("key3", "Hotkey 3", -1));
			this.message3 = this.add(new Setting.Mode("message3", "Message 3", 5, MESSAGES));
		}

		private void send(String msg) {
			long now = System.currentTimeMillis();
			if (now - this.lastSent < 1000L || this.mc.getConnection() == null) {
				return;
			}
			this.lastSent = now;
			if (msg.startsWith("/")) {
				this.mc.getConnection().sendCommand(msg.substring(1));
			} else {
				this.mc.getConnection().sendChat(msg);
			}
		}

		@Override
		public boolean onKey(int key, int action) {
			if (action != 1) {
				return false;
			}
			if (this.key1.matches(key)) {
				this.send(this.message1.mode());
				return true;
			}
			if (this.key2.matches(key)) {
				this.send(this.message2.mode());
				return true;
			}
			if (this.key3.matches(key)) {
				this.send(this.message3.mode());
				return true;
			}
			return false;
		}
	}
}

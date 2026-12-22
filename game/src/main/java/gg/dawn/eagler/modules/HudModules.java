package gg.dawn.eagler.modules;

import gg.dawn.eagler.HudModule;
import gg.dawn.eagler.Setting;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Dawn's HUD category, rebuilt on Eaglercraft's GUI renderer. */
public final class HudModules {
	private HudModules() {
	}

	static String twoDigits(long v) {
		return v < 10 ? "0" + v : Long.toString(v);
	}

	static String formatDuration(long millis) {
		long total = millis / 1000L;
		long h = total / 3600L;
		long m = total / 60L % 60L;
		long s = total % 60L;
		return h > 0 ? h + ":" + twoDigits(m) + ":" + twoDigits(s) : m + ":" + twoDigits(s);
	}

	static String oneDecimal(double v) {
		long tenths = Math.round(v * 10.0);
		long whole = tenths / 10L;
		long frac = Math.abs(tenths % 10L);
		String sign = tenths < 0 && whole == 0 ? "-" : "";
		return sign + whole + "." + frac;
	}

	// --------------------------------------------------------------- FPS

	public static final class Fps extends HudModule.Text {
		public Fps() {
			super("fps", "FPS", "Display your frames per second", true, 0.005, 0.005, "FPS");
		}

		@Override
		protected String value() {
			return Integer.toString(this.mc.getFps());
		}
	}

	// --------------------------------------------------------------- CPS

	public static final class Cps extends HudModule.Text {
		private final long[] left = new long[64];
		private final long[] right = new long[64];
		private int leftHead;
		private int rightHead;
		public final Setting.Bool showRight;

		public Cps() {
			super("cps", "CPS", "Display your clicks per second", true, 0.005, 0.075, "CPS");
			this.showRight = this.add(new Setting.Bool("showRight", "Show Right Click", true));
		}

		public void click(int button) {
			long now = System.currentTimeMillis();
			if (button == 0) {
				this.left[this.leftHead++ & 63] = now;
			} else if (button == 1) {
				this.right[this.rightHead++ & 63] = now;
			}
		}

		private static int count(long[] ring) {
			long cutoff = System.currentTimeMillis() - 1000L;
			int c = 0;
			for (long t : ring) {
				if (t > cutoff) {
					c++;
				}
			}
			return c;
		}

		public int leftCps() {
			return count(this.left);
		}

		public int rightCps() {
			return count(this.right);
		}

		@Override
		protected String value() {
			return this.showRight.on() ? this.leftCps() + " | " + this.rightCps() : Integer.toString(this.leftCps());
		}
	}

	// --------------------------------------------------------------- Ping

	public static final class Ping extends HudModule.Text {
		public Ping() {
			super("ping", "Ping", "Display your latency to the server", false, 0.005, 0.40, "Ping");
		}

		@Override
		protected String value() {
			LocalPlayer p = this.mc.player;
			ClientPacketListener c = this.mc.getConnection();
			if (p == null || c == null) {
				return "0 ms";
			}
			PlayerInfo info = c.getPlayerInfo(p.getUUID());
			return (info == null ? 0 : info.getLatency()) + " ms";
		}
	}

	// --------------------------------------------------------------- Coordinates

	public static final class Coordinates extends HudModule {
		public final Setting.Bool showFacing;
		public final Setting.Bool decimals;
		public final Setting.Mode layout;

		public Coordinates() {
			super("coordinates", "Coordinates", "Display your current position", Category.HUD, true, 0.005, 0.145);
			this.layout = this.add(new Setting.Mode("layout", "Layout", 0, "Vertical", "Horizontal"));
			this.showFacing = this.add(new Setting.Bool("showFacing", "Show Facing", true));
			this.decimals = this.add(new Setting.Bool("decimals", "Show Decimals", false));
		}

		private String fmt(double v) {
			return this.decimals.on() ? oneDecimal(v) : Long.toString((long)Math.floor(v));
		}

		private List<String> lines() {
			List<String> out = new ArrayList<>();
			LocalPlayer p = this.mc.player;
			double x = p == null ? 0 : p.getX();
			double y = p == null ? 64 : p.getY();
			double z = p == null ? 0 : p.getZ();
			if (this.layout.get() == 1) {
				out.add("XYZ: " + this.fmt(x) + " " + this.fmt(y) + " " + this.fmt(z));
			} else {
				out.add("X: " + this.fmt(x));
				out.add("Y: " + this.fmt(y));
				out.add("Z: " + this.fmt(z));
			}
			if (this.showFacing.on()) {
				out.add("Facing: " + Direction.facing(p == null ? 0F : p.getYRot(), false));
			}
			return out;
		}

		@Override
		public int width() {
			int w = 0;
			for (String s : this.lines()) {
				w = Math.max(w, this.font().width(s));
			}
			return w + 8;
		}

		@Override
		public int height() {
			return this.lines().size() * 10 + 6;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			List<String> lines = this.lines();
			this.drawBackground(g, this.width(), this.height());
			int y = 4;
			for (String s : lines) {
				this.drawText(g, s, 4, y, this.textColor.argb());
				y += 10;
			}
		}
	}

	// --------------------------------------------------------------- Direction

	public static final class Direction extends HudModule.Text {
		public final Setting.Bool showYaw;

		public Direction() {
			super("direction", "Direction", "Display the direction you are facing", false, 0.005, 0.47, "Facing");
			this.showYaw = this.add(new Setting.Bool("showYaw", "Show Yaw", false));
		}

		static String facing(float yaw, boolean shortForm) {
			float w = ((yaw % 360F) + 360F) % 360F;
			String[] longNames = {"South", "South West", "West", "North West", "North", "North East", "East", "South East"};
			String[] shortNames = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
			int i = Math.round(w / 45F) & 7;
			return shortForm ? shortNames[i] : longNames[i];
		}

		@Override
		protected String value() {
			LocalPlayer p = this.mc.player;
			float yaw = p == null ? 0F : p.getYRot();
			String dir = facing(yaw, false);
			if (this.showYaw.on()) {
				float w = ((yaw % 360F) + 360F) % 360F;
				dir += " (" + oneDecimal(w > 180F ? w - 360F : w) + ")";
			}
			return dir;
		}
	}

	// --------------------------------------------------------------- Keystrokes

	public static final class Keystrokes extends HudModule {
		public final Setting.Color pressedColor;
		public final Setting.Color pressedTextColor;
		public final Setting.Bool showMouse;
		public final Setting.Bool showSpace;
		public final Setting.Bool showCps;
		private final float[] fade = new float[7];

		public Keystrokes() {
			super("keystrokes", "Keystrokes", "Display your movement keys and clicks", Category.HUD, true, 1.0, 0.005);
			this.pressedColor = this.add(new Setting.Color("pressedColor", "Pressed Color", 0xC0FFFFFF));
			this.pressedTextColor = this.add(new Setting.Color("pressedTextColor", "Pressed Text Color", 0xFF000000));
			this.showMouse = this.add(new Setting.Bool("showMouse", "Show Mouse Buttons", true));
			this.showSpace = this.add(new Setting.Bool("showSpace", "Show Space Bar", true));
			this.showCps = this.add(new Setting.Bool("showCps", "Show CPS", true));
		}

		private static final int K = 22;
		private static final int GAP = 2;

		@Override
		public int width() {
			return K * 3 + GAP * 2;
		}

		@Override
		public int height() {
			int h = K * 2 + GAP;
			if (this.showMouse.on()) {
				h += GAP + K;
			}
			if (this.showSpace.on()) {
				h += GAP + 12;
			}
			return h;
		}

		private static String keyLabel(KeyMapping key) {
			String s = key.getTranslatedKeyMessage().getString();
			return s.length() > 4 ? s.substring(0, 1).toUpperCase() : s.toUpperCase();
		}

		private void key(GuiGraphicsExtractor g, int idx, int x, int y, int w, int h, boolean down, String label, String sub) {
			float target = down ? 1F : 0F;
			this.fade[idx] += (target - this.fade[idx]) * 0.35F;
			int bg = lerpColor(this.backgroundColor.argb(), this.pressedColor.argb(), this.fade[idx]);
			int fg = lerpColor(this.textColor.argb(), this.pressedTextColor.argb(), this.fade[idx]);
			if (this.background.on() || down) {
				g.fill(x, y, x + w, y + h, bg);
			}
			if (sub == null) {
				g.centeredText(this.font(), label, x + w / 2, y + (h - 8) / 2, fg);
			} else {
				g.centeredText(this.font(), label, x + w / 2, y + 3, fg);
				g.pose().pushMatrix();
				g.pose().translate(x + w / 2F, y + h - 8F);
				g.pose().scale(0.5F, 0.5F);
				g.centeredText(this.font(), sub, 0, 0, fg);
				g.pose().popMatrix();
			}
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			var o = this.mc.options;
			this.key(g, 0, K + GAP, 0, K, K, o.keyUp.isDown(), keyLabel(o.keyUp), null);
			int row = K + GAP;
			this.key(g, 1, 0, row, K, K, o.keyLeft.isDown(), keyLabel(o.keyLeft), null);
			this.key(g, 2, K + GAP, row, K, K, o.keyDown.isDown(), keyLabel(o.keyDown), null);
			this.key(g, 3, (K + GAP) * 2, row, K, K, o.keyRight.isDown(), keyLabel(o.keyRight), null);
			row += K + GAP;
			if (this.showMouse.on()) {
				int half = (this.width() - GAP) / 2;
				Cps cps = gg.dawn.eagler.DawnClient.cps;
				String l = this.showCps.on() && cps != null ? cps.leftCps() + " CPS" : null;
				String r = this.showCps.on() && cps != null ? cps.rightCps() + " CPS" : null;
				this.key(g, 4, 0, row, half, K, o.keyAttack.isDown(), "LMB", l);
				this.key(g, 5, half + GAP, row, this.width() - half - GAP, K, o.keyUse.isDown(), "RMB", r);
				row += K + GAP;
			}
			if (this.showSpace.on()) {
				boolean down = o.keyJump.isDown();
				float target = down ? 1F : 0F;
				this.fade[6] += (target - this.fade[6]) * 0.35F;
				int bg = lerpColor(this.backgroundColor.argb(), this.pressedColor.argb(), this.fade[6]);
				int fg = lerpColor(this.textColor.argb(), this.pressedTextColor.argb(), this.fade[6]);
				if (this.background.on() || down) {
					g.fill(0, row, this.width(), row + 12, bg);
				}
				int cx = this.width() / 2;
				g.fill(cx - 12, row + 5, cx + 12, row + 6, fg);
			}
		}
	}

	static int lerpColor(int a, int b, float t) {
		t = Math.max(0F, Math.min(1F, t));
		int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		int ra = (int)(aa + (ba - aa) * t);
		int rr = (int)(ar + (br - ar) * t);
		int rg = (int)(ag + (bg - ag) * t);
		int rb = (int)(ab + (bb - ab) * t);
		return ra << 24 | rr << 16 | rg << 8 | rb;
	}

	// --------------------------------------------------------------- Armor

	public static final class ArmorStatus extends HudModule {
		public final Setting.Bool showMainHand;
		public final Setting.Mode durability;

		public ArmorStatus() {
			super("armorstatus", "Armor Status", "Display your armor and its durability", Category.HUD, false, 1.0, 0.40);
			this.showMainHand = this.add(new Setting.Bool("showMainHand", "Show Held Item", true));
			this.durability = this.add(new Setting.Mode("durability", "Durability", 0, "Value", "Percent", "Hidden"));
		}

		private List<ItemStack> items(boolean editor) {
			List<ItemStack> out = new ArrayList<>();
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return out;
			}
			EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
			for (EquipmentSlot slot : slots) {
				ItemStack s = p.getItemBySlot(slot);
				if (!s.isEmpty()) {
					out.add(s);
				}
			}
			if (this.showMainHand.on() && !p.getMainHandItem().isEmpty()) {
				out.add(p.getMainHandItem());
			}
			return out;
		}

		private String dura(ItemStack s) {
			if (!s.isDamageableItem() || this.durability.get() == 2) {
				return s.getCount() > 1 ? Integer.toString(s.getCount()) : "";
			}
			int left = s.getMaxDamage() - s.getDamageValue();
			if (this.durability.get() == 1) {
				return Math.round(left * 100F / s.getMaxDamage()) + "%";
			}
			return Integer.toString(left);
		}

		@Override
		public boolean visible() {
			return !this.items(false).isEmpty();
		}

		@Override
		public int width() {
			int w = 0;
			for (ItemStack s : this.items(true)) {
				w = Math.max(w, this.font().width(this.dura(s)));
			}
			return 20 + w + 4;
		}

		@Override
		public int height() {
			return Math.max(1, this.items(true).size()) * 18 + 2;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			List<ItemStack> items = this.items(editor);
			this.drawBackground(g, this.width(), this.height());
			int y = 1;
			for (ItemStack s : items) {
				g.item(s, 2, y);
				String d = this.dura(s);
				int color = this.textColor.argb();
				if (s.isDamageableItem() && this.durability.get() != 2) {
					float f = (s.getMaxDamage() - s.getDamageValue()) / (float)s.getMaxDamage();
					color = f > 0.5F ? 0xFF55FF55 : (f > 0.2F ? 0xFFFFAA00 : 0xFFFF5555);
				}
				this.drawText(g, d, 20, y + 5, color);
				y += 18;
			}
			if (items.isEmpty() && editor) {
				this.drawText(g, "Armor", 4, 5, this.textColor.argb());
			}
		}
	}

	// --------------------------------------------------------------- Potions

	public static final class PotionEffects extends HudModule {
		public PotionEffects() {
			super("potioneffects", "Potion Effects", "Display your active effects", Category.HUD, false, 1.0, 0.62);
		}

		private List<String> lines() {
			List<String> out = new ArrayList<>();
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return out;
			}
			Collection<MobEffectInstance> effects = p.getActiveEffects();
			for (MobEffectInstance e : effects) {
				String name = e.getEffect().value().getDisplayName().getString();
				if (e.getAmplifier() > 0) {
					name += " " + (e.getAmplifier() + 1);
				}
				out.add(name + "  " + MobEffectUtil.formatDuration(e, 1.0F, 20.0F).getString());
			}
			return out;
		}

		@Override
		public boolean visible() {
			return !this.lines().isEmpty();
		}

		@Override
		public int width() {
			int w = this.font().width("Effects");
			for (String s : this.lines()) {
				w = Math.max(w, this.font().width(s));
			}
			return w + 8;
		}

		@Override
		public int height() {
			return Math.max(1, this.lines().size()) * 10 + 6;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			List<String> lines = this.lines();
			if (lines.isEmpty()) {
				lines.add("Effects");
			}
			this.drawBackground(g, this.width(), this.height());
			int y = 4;
			for (String s : lines) {
				this.drawText(g, s, 4, y, this.textColor.argb());
				y += 10;
			}
		}
	}

	// --------------------------------------------------------------- Clock

	public static final class Clock extends HudModule.Text {
		public final Setting.Bool twelveHour;
		public final Setting.Bool seconds;

		public Clock() {
			super("time", "Time", "Display the real-world time", false, 0.005, 0.54, "Time");
			this.twelveHour = this.add(new Setting.Bool("twelveHour", "12 Hour Clock", true));
			this.seconds = this.add(new Setting.Bool("seconds", "Show Seconds", false));
		}

		// Same java.text.SimpleDateFormat path Eaglercraft's screenshot naming uses in the browser.
		private SimpleDateFormat format;
		private int formatKey = -1;

		@Override
		protected String value() {
			int key = (this.twelveHour.on() ? 1 : 0) | (this.seconds.on() ? 2 : 0);
			if (this.format == null || key != this.formatKey) {
				String pattern = this.twelveHour.on() ? (this.seconds.on() ? "h:mm:ss a" : "h:mm a") : (this.seconds.on() ? "HH:mm:ss" : "HH:mm");
				this.format = new SimpleDateFormat(pattern);
				this.formatKey = key;
			}
			try {
				return this.format.format(new Date());
			} catch (RuntimeException e) {
				return "--:--";
			}
		}
	}

	// --------------------------------------------------------------- Server

	public static final class ServerAddress extends HudModule.Text {
		public ServerAddress() {
			super("serveraddress", "Server Address", "Display the server you are playing on", false, 0.005, 0.61, "Server");
		}

		@Override
		protected String value() {
			ServerData data = this.mc.getCurrentServer();
			if (data != null && data.ip != null && !data.ip.isEmpty()) {
				return data.ip;
			}
			return this.mc.isLocalServer() ? "Singleplayer" : "None";
		}
	}

	// --------------------------------------------------------------- Memory

	public static final class Memory extends HudModule.Text {
		public Memory() {
			super("memory", "System Resources", "Display memory usage", false, 0.005, 0.68, "Mem");
		}

		@Override
		protected String value() {
			Runtime rt = Runtime.getRuntime();
			long max = rt.maxMemory();
			long used = rt.totalMemory() - rt.freeMemory();
			if (max <= 0L || max == Long.MAX_VALUE) {
				return used / 1048576L + " MB";
			}
			return used * 100L / max + "% " + used / 1048576L + "/" + max / 1048576L + " MB";
		}
	}

	// --------------------------------------------------------------- Playtime

	public static final class Playtime extends HudModule.Text {
		private long joined = -1L;

		public Playtime() {
			super("playtime", "Playtime", "Display how long you have been in this world", false, 1.0, 0.78, "Playtime");
		}

		@Override
		public void tick() {
			if (this.mc.level == null) {
				this.joined = -1L;
			} else if (this.joined < 0L) {
				this.joined = System.currentTimeMillis();
			}
		}

		@Override
		protected String value() {
			return this.joined < 0L ? "0:00" : formatDuration(System.currentTimeMillis() - this.joined);
		}
	}

	// --------------------------------------------------------------- Stopwatch

	public static final class Stopwatch extends HudModule.Text {
		public final Setting.Key startStop;
		public final Setting.Key reset;
		private long started = -1L;
		private long accumulated;

		public Stopwatch() {
			super("stopwatch", "Stopwatch", "A stopwatch you can start, stop and reset", false, 1.0, 0.85, "Stopwatch");
			this.startStop = this.add(new Setting.Key("startStop", "Start/Stop Key", 80)); // P
			this.reset = this.add(new Setting.Key("reset", "Reset Key", -1));
		}

		@Override
		public boolean onKey(int key, int action) {
			if (action != 1) {
				return false;
			}
			if (this.startStop.matches(key)) {
				if (this.started >= 0L) {
					this.accumulated += System.currentTimeMillis() - this.started;
					this.started = -1L;
				} else {
					this.started = System.currentTimeMillis();
				}
				return true;
			}
			if (this.reset.matches(key)) {
				this.started = -1L;
				this.accumulated = 0L;
				return true;
			}
			return false;
		}

		@Override
		protected String value() {
			long t = this.accumulated + (this.started >= 0L ? System.currentTimeMillis() - this.started : 0L);
			long tenths = t / 100L % 10L;
			return formatDuration(t) + "." + tenths;
		}
	}

	// --------------------------------------------------------------- TPS

	public static final class Tps extends HudModule.Text {
		private long lastGameTime = -1L;
		private long lastReal;
		private double tps = 20.0;

		public Tps() {
			super("tps", "TPS", "Estimate the server's ticks per second", false, 0.005, 0.75, "TPS");
		}

		@Override
		public void tick() {
			if (this.mc.level == null) {
				this.lastGameTime = -1L;
				return;
			}
			long now = System.currentTimeMillis();
			long gt = this.mc.level.getGameTime();
			if (this.lastGameTime < 0L) {
				this.lastGameTime = gt;
				this.lastReal = now;
			} else if (now - this.lastReal >= 2000L) {
				double measured = (gt - this.lastGameTime) * 1000.0 / (now - this.lastReal);
				this.tps = Math.max(0.0, Math.min(20.0, measured));
				this.lastGameTime = gt;
				this.lastReal = now;
			}
		}

		@Override
		protected String value() {
			return oneDecimal(this.tps);
		}
	}

	// --------------------------------------------------------------- Speed

	public static final class Speed extends HudModule.Text {
		private double speed;

		public Speed() {
			super("speed", "Speed", "Display your horizontal speed in blocks per second", false, 0.005, 0.82, "Speed");
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				this.speed = 0;
				return;
			}
			double dx = p.getX() - p.xo;
			double dz = p.getZ() - p.zo;
			this.speed = Math.sqrt(dx * dx + dz * dz) * 20.0;
		}

		@Override
		protected String value() {
			return oneDecimal(this.speed) + " b/s";
		}
	}

	// --------------------------------------------------------------- Pack

	public static final class PackDisplay extends HudModule.Text {
		public PackDisplay() {
			super("packdisplay", "Pack Display", "Display your active resource pack", false, 1.0, 0.92, "Pack");
		}

		@Override
		protected String value() {
			String name = "Default";
			try {
				for (Pack pack : this.mc.getResourcePackRepository().getSelectedPacks()) {
					String id = pack.getId();
					if (!"vanilla".equals(id) && !id.startsWith("fabric") && !"server".equals(id)) {
						name = pack.getTitle().getString();
					}
				}
			} catch (RuntimeException ignored) {
			}
			return name;
		}
	}

	// --------------------------------------------------------------- Day

	public static final class DayCounter extends HudModule.Text {
		public DayCounter() {
			super("daycounter", "Day Counter", "Display the current in-game day", false, 0.005, 0.89, "Day");
		}

		@Override
		protected String value() {
			return this.mc.level == null ? "0" : Long.toString(this.mc.level.getOverworldClockTime() / 24000L);
		}
	}
}

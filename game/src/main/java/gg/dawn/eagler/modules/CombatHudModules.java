package gg.dawn.eagler.modules;

import gg.dawn.eagler.HudModule;
import gg.dawn.eagler.Setting;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Second batch of Dawn HUD modules: combat info and inventory helpers. */
public final class CombatHudModules {
	private CombatHudModules() {
	}

	// --------------------------------------------------------------- Combo Display

	public static final class ComboDisplay extends HudModule.Text {
		private Entity pendingTarget;
		private int pendingTicks;
		private int combo;
		private long lastHit;
		private int lastHurtTime;

		public ComboDisplay() {
			super("combodisplay", "Combo Display", "Display number of consecutive hits", false, 0.4, 0.75, "Combo");
		}

		public void onAttack(Entity target) {
			this.pendingTarget = target;
			this.pendingTicks = 4;
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				this.combo = 0;
				return;
			}
			if (this.pendingTarget instanceof LivingEntity living && this.pendingTicks > 0) {
				this.pendingTicks--;
				if (living.hurtTime > 0) {
					this.combo++;
					this.lastHit = System.currentTimeMillis();
					this.pendingTarget = null;
				}
			}
			if (p.hurtTime > 0 && this.lastHurtTime == 0) {
				this.combo = 0;
			}
			this.lastHurtTime = p.hurtTime;
			if (this.combo > 0 && System.currentTimeMillis() - this.lastHit > 3000L) {
				this.combo = 0;
			}
		}

		@Override
		protected String line() {
			return this.combo == 0 ? "No Combo" : this.combo + " Combo";
		}

		@Override
		protected String value() {
			return Integer.toString(this.combo);
		}
	}

	// --------------------------------------------------------------- Reach Display

	public static final class ReachDisplay extends HudModule.Text {
		private double reach = -1.0;
		private long time;

		public ReachDisplay() {
			super("reachdisplay", "Reach Display", "Shows the distance when hitting a player", false, 0.4, 0.80, "Reach");
		}

		public void onAttack(Entity target) {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			Vec3 eye = p.getEyePosition();
			AABB box = target.getBoundingBox();
			double cx = Math.max(box.minX, Math.min(eye.x, box.maxX));
			double cy = Math.max(box.minY, Math.min(eye.y, box.maxY));
			double cz = Math.max(box.minZ, Math.min(eye.z, box.maxZ));
			this.reach = eye.distanceTo(new Vec3(cx, cy, cz));
			this.time = System.currentTimeMillis();
		}

		@Override
		protected String value() {
			if (this.reach < 0 || System.currentTimeMillis() - this.time > 3000L) {
				return "Hasn't attacked";
			}
			long hundredths = Math.round(this.reach * 100.0);
			long frac = hundredths % 100L;
			return hundredths / 100L + "." + (frac < 10 ? "0" : "") + frac + " blocks";
		}
	}

	// --------------------------------------------------------------- Damage Indicator

	public static final class DamageIndicator extends HudModule {
		public final Setting.Bool showName;

		public DamageIndicator() {
			super("damageindicator", "Damage Indicator", "Show the health of the mob you're looking at", Category.HUD, false, 0.5, 0.08);
			this.showName = this.add(new Setting.Bool("showName", "Show Name", true));
		}

		private LivingEntity target() {
			return this.mc.crosshairPickEntity instanceof LivingEntity living ? living : null;
		}

		@Override
		public boolean visible() {
			return this.target() != null;
		}

		private String healthText(LivingEntity e) {
			if (e == null) {
				return "20.0 / 20.0";
			}
			return HudModules.oneDecimal(e.getHealth()) + " / " + HudModules.oneDecimal(e.getMaxHealth());
		}

		@Override
		public int width() {
			LivingEntity e = this.target();
			int w = this.font().width(this.healthText(e)) + 12;
			if (this.showName.on()) {
				w = Math.max(w, this.font().width(e == null ? "Zombie" : e.getName().getString()));
			}
			return Math.max(w, 70) + 8;
		}

		@Override
		public int height() {
			return this.showName.on() ? 30 : 20;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			LivingEntity e = this.target();
			int w = this.width();
			this.drawBackground(g, w, this.height());
			int y = 4;
			if (this.showName.on()) {
				this.drawText(g, e == null ? "Zombie" : e.getName().getString(), 4, y, this.textColor.argb());
				y += 10;
			}
			float frac = e == null ? 1F : Math.max(0F, Math.min(1F, e.getHealth() / Math.max(1F, e.getMaxHealth())));
			int barColor = frac > 0.5F ? 0xFF55FF55 : (frac > 0.25F ? 0xFFFFAA00 : 0xFFFF5555);
			g.fill(4, y + 10, w - 4, y + 12, 0xFF333333);
			g.fill(4, y + 10, 4 + (int)((w - 8) * frac), y + 12, barColor);
			this.drawText(g, "❤ " + this.healthText(e), 4, y, 0xFFFF5555);
		}
	}

	// --------------------------------------------------------------- Block Indicator

	public static final class BlockIndicator extends HudModule {
		public final Setting.Bool showIcon;
		public final Setting.Bool showPosition;

		public BlockIndicator() {
			super("blockindicator", "Block Indicator", "Show info about the block you're looking at", Category.HUD, false, 0.5, 0.005);
			this.showIcon = this.add(new Setting.Bool("showIcon", "Show Icon", true));
			this.showPosition = this.add(new Setting.Bool("showPosition", "Show Position", false));
		}

		private BlockPos pos() {
			HitResult hit = this.mc.hitResult;
			if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK && this.mc.level != null) {
				return bhr.getBlockPos();
			}
			return null;
		}

		private String name(BlockPos pos) {
			if (pos == null) {
				return "Grass Block";
			}
			return this.mc.level.getBlockState(pos).getBlock().getName().getString();
		}

		@Override
		public boolean visible() {
			return this.pos() != null;
		}

		@Override
		public int width() {
			BlockPos pos = this.pos();
			int w = this.font().width(this.name(pos));
			if (this.showPosition.on()) {
				w = Math.max(w, this.font().width(pos == null ? "0, 64, 0" : pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
			}
			return w + (this.showIcon.on() ? 24 : 8);
		}

		@Override
		public int height() {
			return this.showPosition.on() ? 26 : 20;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			BlockPos pos = this.pos();
			this.drawBackground(g, this.width(), this.height());
			int tx = 4;
			if (this.showIcon.on()) {
				ItemStack icon = pos == null ? new ItemStack(Items.GRASS_BLOCK) : new ItemStack(this.mc.level.getBlockState(pos).getBlock().asItem());
				if (!icon.isEmpty()) {
					g.item(icon, 2, 2);
				}
				tx = 20;
			}
			this.drawText(g, this.name(pos), tx, this.showPosition.on() ? 4 : 6, this.textColor.argb());
			if (this.showPosition.on()) {
				String p = pos == null ? "0, 64, 0" : pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
				this.drawText(g, p, tx, 15, 0xFFAAAAAA);
			}
		}
	}

	// --------------------------------------------------------------- Player Model

	public static final class PlayerModel extends HudModule {
		public PlayerModel() {
			super("playermodel", "Player Model", "Render your player model in the HUD", Category.HUD, false, 1.0, 0.5);
			this.background.set(false);
		}

		@Override
		public int width() {
			return 40;
		}

		@Override
		public int height() {
			return 70;
		}

		@Override
		public boolean absolute() {
			return true;
		}

		@Override
		public boolean visible() {
			return this.mc.player != null;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
		}

		@Override
		public void renderAbsolute(GuiGraphicsExtractor g, int x, int y, float scale, boolean editor) {
			int w = Math.round(this.width() * scale);
			int h = Math.round(this.height() * scale);
			if (this.background.on()) {
				g.fill(x, y, x + w, y + h, this.backgroundColor.argb());
			}
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			int size = Math.round(30 * scale);
			float cx = x + w / 2F;
			float cy = y + h / 3F;
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x, y, x + w, y + h, size, 0.0625F, cx - 15F, cy, p);
		}
	}

	// --------------------------------------------------------------- Mousestrokes

	public static final class Mousestrokes extends HudModule {
		private double dx;
		private double dy;

		public Mousestrokes() {
			super("mousestrokes", "Mousestrokes", "Displays mouse movement", Category.HUD, false, 1.0, 0.40);
		}

		public void onMouse(double mx, double my) {
			this.dx = Math.max(-18, Math.min(18, this.dx + mx * 0.15));
			this.dy = Math.max(-18, Math.min(18, this.dy + my * 0.15));
		}

		@Override
		public int width() {
			return 40;
		}

		@Override
		public int height() {
			return 40;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			this.drawBackground(g, 40, 40);
			g.fill(19, 4, 21, 36, 0x30FFFFFF);
			g.fill(4, 19, 36, 21, 0x30FFFFFF);
			int px = 20 + (int)Math.round(this.dx);
			int py = 20 + (int)Math.round(this.dy);
			g.fill(px - 2, py - 2, px + 2, py + 2, this.textColor.argb());
			this.dx *= 0.85;
			this.dy *= 0.85;
		}
	}

	// --------------------------------------------------------------- Item Counter

	public static final class ItemCounter extends HudModule {
		private final Item[] items = {
			Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL,
			Items.ARROW, Items.SPLASH_POTION, Items.EXPERIENCE_BOTTLE
		};
		private final Setting.Bool[] toggles;
		public final Setting.Bool hideZero;

		public ItemCounter() {
			super("itemcounter", "Item Counter", "Count important items in your inventory", Category.HUD, false, 1.0, 0.55);
			String[] names = {"Totems", "Golden Apples", "Enchanted Apples", "Ender Pearls", "Arrows", "Splash Potions", "XP Bottles"};
			this.toggles = new Setting.Bool[names.length];
			for (int i = 0; i < names.length; i++) {
				this.toggles[i] = this.add(new Setting.Bool("count" + i, "Count " + names[i], true));
			}
			this.hideZero = this.add(new Setting.Bool("hideZero", "Hide When Zero", true));
		}

		private int count(Item item) {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return 0;
			}
			Inventory inv = p.getInventory();
			int c = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				if (s.is(item)) {
					c += s.getCount();
				}
			}
			return c;
		}

		private List<Integer> rows(boolean editor) {
			List<Integer> out = new ArrayList<>();
			for (int i = 0; i < this.items.length; i++) {
				if (this.toggles[i].on() && (editor || !this.hideZero.on() || this.count(this.items[i]) > 0)) {
					out.add(i);
				}
			}
			return out;
		}

		@Override
		public boolean visible() {
			return !this.rows(false).isEmpty();
		}

		@Override
		public int width() {
			return 46;
		}

		@Override
		public int height() {
			return Math.max(1, this.rows(true).size()) * 18 + 2;
		}

		@Override
		public void render(GuiGraphicsExtractor g, boolean editor) {
			List<Integer> rows = this.rows(editor);
			this.drawBackground(g, this.width(), this.height());
			int y = 1;
			for (int i : rows) {
				g.item(new ItemStack(this.items[i]), 2, y);
				this.drawText(g, Integer.toString(this.count(this.items[i])), 22, y + 5, this.textColor.argb());
				y += 18;
			}
		}
	}

	// --------------------------------------------------------------- Shield Status

	public static final class ShieldStatus extends HudModule.Text {
		public ShieldStatus() {
			super("shieldstatus", "Shield Status", "Display shield status in combat", false, 0.4, 0.85, "Shield");
		}

		private ItemStack shield() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return ItemStack.EMPTY;
			}
			for (InteractionHand hand : InteractionHand.values()) {
				ItemStack s = p.getItemInHand(hand);
				if (s.is(Items.SHIELD)) {
					return s;
				}
			}
			return ItemStack.EMPTY;
		}

		@Override
		public boolean visible() {
			return !this.shield().isEmpty();
		}

		@Override
		protected String value() {
			LocalPlayer p = this.mc.player;
			ItemStack s = this.shield();
			if (p == null || s.isEmpty()) {
				return "Ready";
			}
			if (p.getCooldowns().isOnCooldown(s)) {
				float pct = p.getCooldowns().getCooldownPercent(s, 0F);
				return "Disabled (" + HudModules.oneDecimal(pct * 5.0) + "s)";
			}
			return p.isBlocking() ? "Blocking" : "Ready";
		}
	}

	// --------------------------------------------------------------- Jump Reset

	public static final class JumpReset extends HudModule.Text {
		private int ticks;
		private int hurtTick = -1000;
		private int jumpTick = -1000;
		private int lastHurtTime;
		private boolean wasOnGround = true;
		private String result = "";
		private long resultTime;

		public JumpReset() {
			super("jumpreset", "Jump Reset", "Shows how close you were to a perfect jump reset", false, 0.4, 0.70, "Jump Reset");
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			this.ticks++;
			if (p.hurtTime > 0 && this.lastHurtTime == 0) {
				this.hurtTick = this.ticks;
				this.evaluate();
			}
			this.lastHurtTime = p.hurtTime;
			boolean onGround = p.onGround();
			if (this.wasOnGround && !onGround && p.getDeltaMovement().y > 0.3) {
				this.jumpTick = this.ticks;
				this.evaluate();
			}
			this.wasOnGround = onGround;
		}

		private void evaluate() {
			int delta = this.jumpTick - this.hurtTick;
			if (Math.abs(delta) > 6 || this.hurtTick < 0 || this.jumpTick < 0) {
				return;
			}
			if (this.jumpTick < this.hurtTick && this.ticks != this.hurtTick) {
				return;
			}
			if (delta == 0) {
				this.result = "Perfect";
			} else if (delta < 0) {
				this.result = "Early (" + -delta + " tick" + (delta == -1 ? ")" : "s)");
			} else {
				this.result = "Late (" + delta + " tick" + (delta == 1 ? ")" : "s)");
			}
			this.resultTime = System.currentTimeMillis();
		}

		@Override
		public boolean visible() {
			return !this.result.isEmpty() && System.currentTimeMillis() - this.resultTime < 3000L;
		}

		@Override
		protected String value() {
			return this.result.isEmpty() ? "Perfect" : this.result;
		}
	}

	// --------------------------------------------------------------- Item Info

	public static final class ItemInfo extends HudModule {
		private ItemStack last = ItemStack.EMPTY;
		private int lastSlot = -1;
		private long changed;
		public final Setting.Num seconds;

		public ItemInfo() {
			super("iteminfo", "Item Info", "Display enchantments when you switch to an item", Category.HUD, false, 0.5, 0.62);
			this.seconds = this.add(new Setting.Num("seconds", "Show For", 3, 1, 10, 1, "s"));
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			ItemStack held = p.getMainHandItem();
			int slot = p.getInventory().getSelectedSlot();
			if (slot != this.lastSlot || !ItemStack.isSameItemSameComponents(held, this.last)) {
				this.lastSlot = slot;
				this.last = held.copy();
				this.changed = System.currentTimeMillis();
			}
		}

		private List<String> lines() {
			List<String> out = new ArrayList<>();
			ItemEnchantments enchants = this.last.getEnchantments();
			for (Object2IntMap.Entry<Holder<Enchantment>> e : enchants.entrySet()) {
				out.add(Enchantment.getFullname(e.getKey(), e.getIntValue()).getString());
			}
			return out;
		}

		@Override
		public boolean visible() {
			return !this.last.isEmpty() && !this.lines().isEmpty()
				&& System.currentTimeMillis() - this.changed < this.seconds.asInt() * 1000L;
		}

		@Override
		public int width() {
			int w = this.font().width("Sharpness V");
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
				lines.add("Sharpness V");
			}
			this.drawBackground(g, this.width(), this.height());
			int y = 4;
			for (String s : lines) {
				this.drawText(g, s, 4, y, 0xFFAAAAFF);
				y += 10;
			}
		}
	}
}

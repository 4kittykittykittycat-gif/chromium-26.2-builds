package gg.dawn.eagler.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import gg.dawn.eagler.DawnClient;
import gg.dawn.eagler.Module;
import gg.dawn.eagler.Setting;
import gg.dawn.eagler.screen.KeybindSearchScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dawn's remaining modules (batch 3). */
public final class ExtraModules {
	private ExtraModules() {
	}

	static String roman(int n) {
		String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return n >= 0 && n < r.length ? r[n] : Integer.toString(n);
	}

	// --------------------------------------------------------------- Attack Indicator

	public static final class AttackIndicator extends Module {
		public final Setting.Bool percentage;
		public final Setting.Bool onlyTargeting;

		public AttackIndicator() {
			super("attackindicator", "Attack Indicator", "Show your attack cooldown as a percentage", Category.PVP, false);
			this.percentage = this.add(new Setting.Bool("percentage", "Show Percentage", true));
			this.onlyTargeting = this.add(new Setting.Bool("onlyTargeting", "Only When Looking At Entity", false));
		}

		@Override
		public void renderOverlay(GuiGraphicsExtractor g) {
			LocalPlayer p = this.mc.player;
			if (p == null || !this.percentage.on() || !this.mc.options.getCameraType().isFirstPerson()) {
				return;
			}
			if (this.onlyTargeting.on() && this.mc.crosshairPickEntity == null) {
				return;
			}
			float strength = p.getAttackStrengthScale(0.0F);
			if (strength >= 1.0F) {
				return;
			}
			String text = Math.round(strength * 100.0F) + "%";
			int color = strength > 0.9F ? 0xFF55FF55 : (strength > 0.5F ? 0xFFFFFF55 : 0xFFFF5555);
			g.centeredText(this.mc.font, text, g.guiWidth() / 2, g.guiHeight() / 2 + 18, color);
		}
	}

	// --------------------------------------------------------------- Autohide HUD

	public static final class AutohideHud extends Module {
		public final Setting.Num seconds;
		private long lastActive = System.currentTimeMillis();
		private int lastSlot = -1;
		private float lastHealth = -1F;
		private int lastFood = -1;
		private float lastXp = -1F;

		public AutohideHud() {
			super("autohidehud", "Autohide HUD", "Hide the hotbar and status bars while idle", Category.HUD, false);
			this.seconds = this.add(new Setting.Num("seconds", "Hide After", 5, 1, 30, 1, "s"));
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			int slot = p.getInventory().getSelectedSlot();
			float health = p.getHealth();
			int food = p.getFoodData().getFoodLevel();
			float xp = p.experienceProgress + p.experienceLevel;
			boolean busy = p.hurtTime > 0 || p.isUsingItem() || p.getAirSupply() < p.getMaxAirSupply()
				|| health < p.getMaxHealth() || food < 20 || this.mc.gui.screen() != null;
			if (busy || slot != this.lastSlot || health != this.lastHealth || food != this.lastFood || xp != this.lastXp) {
				this.lastActive = System.currentTimeMillis();
			}
			this.lastSlot = slot;
			this.lastHealth = health;
			this.lastFood = food;
			this.lastXp = xp;
		}

		public boolean hidden() {
			return System.currentTimeMillis() - this.lastActive > this.seconds.asInt() * 1000L;
		}

		@Override
		public boolean onKey(int key, int action) {
			this.lastActive = System.currentTimeMillis();
			return false;
		}
	}

	// --------------------------------------------------------------- Armor Bar

	public static final class ArmorBar extends Module {
		public final Setting.Bool hideBar;
		public final Setting.Bool showNumber;

		public ArmorBar() {
			super("armorbar", "Armor Bar", "Extra armor bar features", Category.HUD, false);
			this.hideBar = this.add(new Setting.Bool("hideBar", "Hide Armor Bar", false));
			this.showNumber = this.add(new Setting.Bool("showNumber", "Show Armor Points", true));
		}

		public void renderNumber(GuiGraphicsExtractor g, int armor, int xLeft, int y) {
			if (this.showNumber.on()) {
				String s = Integer.toString(armor);
				g.text(this.mc.font, s, xLeft - 2 - this.mc.font.width(s), y + 1, 0xFFFFFFFF, true);
			}
		}
	}

	// --------------------------------------------------------------- Hearts

	public static final class Hearts extends Module {
		public Hearts() {
			super("hearts", "Hearts", "Show all your hearts in a single row", Category.HUD, false);
		}
	}

	// --------------------------------------------------------------- Nick Hider

	public static final class NickHider extends Module {
		public final Setting.Mode nick;
		public final Setting.Bool hideSkin;

		public NickHider() {
			super("nickhider", "Nick Hider", "Hide your name and skin on your screen", Category.UTILITY, false);
			this.nick = this.add(new Setting.Mode("nick", "Replace Name With", 0, "You", "Player", "Me", "Hidden"));
			this.hideSkin = this.add(new Setting.Bool("hideSkin", "Hide Your Skin", false));
		}

		public String ownName() {
			LocalPlayer p = this.mc.player;
			return p == null ? null : p.getGameProfile().name();
		}

		public Component apply(Component message) {
			String name = this.ownName();
			if (name == null || name.isEmpty()) {
				return message;
			}
			String text = message.getString();
			if (!text.contains(name)) {
				return message;
			}
			return Component.literal(text.replace(name, this.nick.mode())).withStyle(message.getStyle());
		}

		public boolean hidesSkin(AbstractClientPlayer player) {
			return this.hideSkin.on() && player == this.mc.player;
		}
	}

	// --------------------------------------------------------------- Subtitles

	public static final class Subtitles extends Module {
		public final Setting.Color background;
		public final Setting.Color text;

		public Subtitles() {
			super("subtitles", "Subtitles", "Change subtitle colours", Category.HUD, false);
			this.background = this.add(new Setting.Color("background", "Background Color", 0xB0000000));
			this.text = this.add(new Setting.Color("text", "Text Color", 0xFFFFFF55));
		}

		public int textColor(int vanilla) {
			float brightness = (vanilla & 0xFF) / 255F;
			int c = this.text.argb();
			int r = (int)((c >> 16 & 0xFF) * brightness);
			int gr = (int)((c >> 8 & 0xFF) * brightness);
			int b = (int)((c & 0xFF) * brightness);
			return 0xFF000000 | r << 16 | gr << 8 | b;
		}
	}

	// --------------------------------------------------------------- Screenshot

	public static final class Screenshot extends Module {
		public final Setting.Bool hideMessage;

		public Screenshot() {
			super("screenshot", "Screenshot", "Extra screenshot options", Category.UTILITY, false);
			this.hideMessage = this.add(new Setting.Bool("hideMessage", "Hide Chat Message", true));
		}

		public boolean drop(Component message) {
			return this.hideMessage.on() && message.getContents() instanceof TranslatableContents tc && tc.getKey().startsWith("screenshot.");
		}
	}

	// --------------------------------------------------------------- Potion Help

	public static final class PotionHelp extends Module {
		public PotionHelp() {
			super("potionhelp", "Potion Help", "Label potions with their effect so they're easy to tell apart", Category.PVP, false);
		}

		public void decorate(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
			PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
			if (contents == null) {
				return;
			}
			for (MobEffectInstance e : contents.getAllEffects()) {
				String name = e.getEffect().value().getDisplayName().getString();
				String label = (name.length() > 3 ? name.substring(0, 3) : name) + (e.getAmplifier() > 0 ? roman(e.getAmplifier() + 1) : "");
				g.pose().pushMatrix();
				g.pose().translate(x, y);
				g.pose().scale(0.5F, 0.5F);
				g.text(font, label, 0, 0, 0xFFFFFFFF, true);
				g.pose().popMatrix();
				return;
			}
		}
	}

	// --------------------------------------------------------------- Team Tracker

	public static final class TeamTracker extends Module {
		public final Setting.Bool allPlayers;
		public final Setting.Num range;

		public TeamTracker() {
			super("teamtracker", "Team Tracker", "Show where your teammates are through walls", Category.PVP, false);
			this.allPlayers = this.add(new Setting.Bool("allPlayers", "Track All Players", false));
			this.range = this.add(new Setting.Num("range", "Range", 128, 16, 512, 16));
		}

		public void emit() {
			LocalPlayer self = this.mc.player;
			if (self == null || this.mc.level == null) {
				return;
			}
			for (AbstractClientPlayer p : this.mc.level.players()) {
				if (p == self || p.isInvisibleTo(self)) {
					continue;
				}
				if (!this.allPlayers.on() && (p.getTeam() == null || !self.isAlliedTo(p))) {
					continue;
				}
				double dist = Math.sqrt(p.distanceToSqr(self));
				if (dist > this.range.get()) {
					continue;
				}
				Gizmos.billboardTextOverMob(p, 0, "▼ " + p.getName().getString() + " " + (int)dist + "m", 0xFF55FFFF, 0.6F);
			}
		}
	}

	// --------------------------------------------------------------- UI Scaling

	public static final class UiScaling extends Module {
		public final Setting.Num scale;
		private int applied = -1;

		public UiScaling() {
			super("uiscaling", "UI Scaling", "Force a GUI scale, even ones the options screen won't offer", Category.UTILITY, false);
			this.scale = this.add(new Setting.Num("scale", "GUI Scale", 2, 1, 8, 1));
		}

		@Override
		public void tick() {
			if (this.scale.asInt() != this.applied) {
				this.applied = this.scale.asInt();
				this.mc.resizeGui();
			}
		}

		@Override
		protected void onDisable() {
			this.applied = -1;
			this.mc.resizeGui();
		}
	}

	// --------------------------------------------------------------- Elytras

	public static final class Elytras extends Module {
		public final Setting.Key swapKey;
		public final Setting.Bool warning;

		public Elytras() {
			super("elytras", "Elytras", "Swap chestplate/elytra with a key and warn on low durability", Category.PVP, false);
			this.swapKey = this.add(new Setting.Key("swapKey", "Swap Key", 71)); // G
			this.warning = this.add(new Setting.Bool("warning", "Low Durability Warning", true));
		}

		private static boolean isChestplate(ItemStack s) {
			Equippable eq = s.get(DataComponents.EQUIPPABLE);
			return eq != null && eq.slot() == EquipmentSlot.CHEST && !s.is(Items.ELYTRA);
		}

		@Override
		public boolean onKey(int key, int action) {
			if (action != 1 || !this.swapKey.matches(key)) {
				return false;
			}
			LocalPlayer p = this.mc.player;
			if (p == null || this.mc.gameMode == null || p.containerMenu != p.inventoryMenu) {
				return true;
			}
			ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
			boolean wantElytra = !chest.is(Items.ELYTRA);
			Inventory inv = p.getInventory();
			int found = -1;
			for (int menuSlot = 9; menuSlot < 45; menuSlot++) {
				int invIndex = menuSlot >= 36 ? menuSlot - 36 : menuSlot;
				ItemStack s = inv.getItem(invIndex);
				if (wantElytra ? s.is(Items.ELYTRA) : isChestplate(s)) {
					found = menuSlot;
					break;
				}
			}
			if (found < 0) {
				this.mc.gui.hud.setOverlayMessage(Component.literal(wantElytra ? "No elytra in your inventory" : "No chestplate in your inventory"), false);
				return true;
			}
			int id = p.inventoryMenu.containerId;
			this.mc.gameMode.handleContainerInput(id, found, 0, ContainerInput.PICKUP, p);
			this.mc.gameMode.handleContainerInput(id, 6, 0, ContainerInput.PICKUP, p);
			this.mc.gameMode.handleContainerInput(id, found, 0, ContainerInput.PICKUP, p);
			return true;
		}

		@Override
		public void renderOverlay(GuiGraphicsExtractor g) {
			LocalPlayer p = this.mc.player;
			if (p == null || !this.warning.on()) {
				return;
			}
			ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
			if (chest.is(Items.ELYTRA) && chest.isDamageableItem()) {
				int left = chest.getMaxDamage() - chest.getDamageValue();
				if (left < chest.getMaxDamage() / 10) {
					g.centeredText(this.mc.font, "Elytra durability low: " + left, g.guiWidth() / 2, g.guiHeight() / 2 - 30, 0xFFFF5555);
				}
			}
		}
	}

	// --------------------------------------------------------------- Keybind Search

	public static final class KeybindSearch extends Module {
		public final Setting.Key key;

		public KeybindSearch() {
			super("searchkeybind", "Keybind Search", "Search all keybinds from a popup", Category.UTILITY, true);
			this.key = this.add(new Setting.Key("key", "Open Search", 75)); // K
		}

		@Override
		public boolean onKey(int key, int action) {
			if (action == 1 && this.key.matches(key)) {
				this.mc.gui.setScreen(new KeybindSearchScreen(null));
				return true;
			}
			return false;
		}
	}

	// --------------------------------------------------------------- Custom Advancements Screen

	public static final class CustomAdvancements extends Module {
		public final Setting.Num maxLines;

		public CustomAdvancements() {
			super("customadvancementsscreen", "Custom Advancements Screen", "Show which requirements you still need", Category.UTILITY, false);
			this.maxLines = this.add(new Setting.Num("maxLines", "Max Lines", 10, 3, 30, 1));
		}

		public void render(GuiGraphicsExtractor g, AdvancementProgress progress, int x, int y, int width, boolean above) {
			if (progress == null || progress.isDone()) {
				return;
			}
			List<String> remaining = new ArrayList<>();
			for (String c : progress.getRemainingCriteria()) {
				String s = c.startsWith("minecraft:") ? c.substring(10) : c;
				remaining.add(s.replace('_', ' '));
			}
			if (remaining.isEmpty()) {
				return;
			}
			int max = this.maxLines.asInt();
			int shown = Math.min(remaining.size(), max);
			int lines = shown + 1 + (remaining.size() > max ? 1 : 0);
			int h = lines * 9 + 6;
			int top = above ? y - h : y;
			g.fill(x, top, x + width, top + h, 0xE0101010);
			g.text(this.mc.font, "Still needed:", x + 4, top + 3, 0xFFFFAA00, false);
			for (int i = 0; i < shown; i++) {
				g.text(this.mc.font, "- " + remaining.get(i), x + 4, top + 3 + (i + 1) * 9, 0xFFDDDDDD, false);
			}
			if (remaining.size() > max) {
				g.text(this.mc.font, "...and " + (remaining.size() - max) + " more", x + 4, top + 3 + (shown + 1) * 9, 0xFF999999, false);
			}
		}
	}

	// --------------------------------------------------------------- General

	public static final class General extends Module {
		public final Setting.Bool hideInF3;
		public final Setting.Bool hideInChat;
		public final Setting.Bool dawnMenus;

		public General() {
			super("general", "General", "General Dawn settings", Category.UTILITY, true);
			this.dawnMenus = this.add(new Setting.Bool("dawnMenus", "Dawn Title & Pause Screens", true));
			this.hideInF3 = this.add(new Setting.Bool("hideInF3", "Hide Dawn HUD When F3 Is Open", true));
			this.hideInChat = this.add(new Setting.Bool("hideInChat", "Hide Dawn HUD While Chatting", false));
		}

		public boolean hideHud() {
			if (this.hideInF3.on() && this.mc.debugEntries.isOverlayVisible()) {
				return true;
			}
			return this.hideInChat.on() && this.mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen;
		}
	}

	// --------------------------------------------------------------- Graphics

	public static final class Graphics extends Module {
		public final Setting.Num fireHeight;
		public final Setting.Bool noPumpkin;
		public final Setting.Bool noVignette;

		public Graphics() {
			super("graphics", "Graphics", "Low fire, no pumpkin overlay, no vignette", Category.VISUAL, false);
			this.fireHeight = this.add(new Setting.Num("fireHeight", "Fire Overlay Lowered", 0.3, 0.0, 0.6, 0.05));
			this.noPumpkin = this.add(new Setting.Bool("noPumpkin", "Hide Pumpkin Overlay", true));
			this.noVignette = this.add(new Setting.Bool("noVignette", "Hide Vignette", false));
		}
	}

	// --------------------------------------------------------------- Animations

	public static final class Animations extends Module {
		public final Setting.Bool noCooldownDip;
		public final Setting.Bool instantSwitch;
		public final Setting.Bool noUseDip;

		public Animations() {
			super("animations", "Animations", "1.8-style hand animations", Category.PVP, false);
			this.noCooldownDip = this.add(new Setting.Bool("noCooldownDip", "No Attack Cooldown Dip", true));
			this.instantSwitch = this.add(new Setting.Bool("instantSwitch", "Instant Item Switch", true));
			this.noUseDip = this.add(new Setting.Bool("noUseDip", "No Item Use Dip", false));
		}
	}

	// --------------------------------------------------------------- Glint

	public static final class Glint extends Module {
		public final Setting.Num speed;
		public final Setting.Num strength;
		private double oldSpeed = -1;
		private double oldStrength = -1;

		public Glint() {
			super("glint", "Glint", "Change how strong and fast the enchantment glint is", Category.VISUAL, false);
			this.speed = this.add(new Setting.Num("speed", "Glint Speed", 0.5, 0.0, 1.0, 0.05));
			this.strength = this.add(new Setting.Num("strength", "Glint Strength", 0.75, 0.0, 1.0, 0.05));
		}

		@Override
		public void tick() {
			var o = this.mc.options;
			if (this.oldSpeed < 0) {
				this.oldSpeed = o.glintSpeed().get();
				this.oldStrength = o.glintStrength().get();
			}
			if (!o.glintSpeed().get().equals(this.speed.get())) {
				o.glintSpeed().set(this.speed.get());
			}
			if (!o.glintStrength().get().equals(this.strength.get())) {
				o.glintStrength().set(this.strength.get());
			}
		}

		@Override
		protected void onDisable() {
			if (this.oldSpeed >= 0) {
				this.mc.options.glintSpeed().set(this.oldSpeed);
				this.mc.options.glintStrength().set(this.oldStrength);
			}
			this.oldSpeed = -1;
			this.oldStrength = -1;
		}
	}

	// --------------------------------------------------------------- Motion Blur / Color Saturation

	public static final class MotionBlur extends Module {
		public final Setting.Mode strength;

		public MotionBlur() {
			super("motionblur", "Motion Blur", "Blur your vision when you move (keep it low)", Category.VISUAL, false);
			this.strength = this.add(new Setting.Mode("strength", "Strength", 1, "Low", "Medium", "High", "Very High"));
		}

		public Identifier effect() {
			return Identifier.withDefaultNamespace("dawn_motion_blur_" + (this.strength.get() + 1));
		}
	}

	public static final class ColorSaturation extends Module {
		public final Setting.Mode level;

		public ColorSaturation() {
			super("colorsaturation", "Color Saturation", "Make the world more or less colorful", Category.VISUAL, false);
			this.level = this.add(new Setting.Mode("level", "Saturation", 5, "0%", "25%", "50%", "75%", "100%", "125%", "150%", "200%"));
		}

		public Identifier effect() {
			int[] pct = {0, 25, 50, 75, 100, 125, 150, 200};
			int p = pct[this.level.get()];
			return p == 100 ? null : Identifier.withDefaultNamespace("dawn_saturation_" + p);
		}
	}

	// --------------------------------------------------------------- Dark Mode

	public static final class DarkMode extends Module {
		public final Setting.Num darkness;

		public DarkMode() {
			super("darkmode", "Dark Mode", "Dark container and inventory screens", Category.VISUAL, false);
			this.darkness = this.add(new Setting.Num("darkness", "Darkness", 70, 30, 90, 5, "%"));
		}

		public void darken(GuiGraphicsExtractor g, int w, int h) {
			int a = (int)(this.darkness.get() / 100.0 * 255.0);
			g.fill(0, 0, w, h, a << 24 | 0x101014);
		}
	}

	// --------------------------------------------------------------- Loot Beams

	public static final class LootBeams extends Module {
		public final Setting.Mode minRarity;
		public final Setting.Num height;

		public LootBeams() {
			super("lootbeams", "Loot Beams", "Add a beam above dropped items", Category.VISUAL, false);
			this.minRarity = this.add(new Setting.Mode("minRarity", "Minimum Rarity", 0, "Common", "Uncommon", "Rare", "Epic"));
			this.height = this.add(new Setting.Num("height", "Beam Height", 3, 1, 10, 0.5));
		}

		public void emit() {
			if (this.mc.level == null || this.mc.player == null) {
				return;
			}
			int[] colors = {0xC0FFFFFF, 0xC0FFFF55, 0xC055FFFF, 0xC0FF55FF};
			for (Entity e : this.mc.level.entitiesForRendering()) {
				if (!(e instanceof ItemEntity item) || e.distanceToSqr(this.mc.player) > 64 * 64) {
					continue;
				}
				int rarity = Math.min(3, item.getItem().getRarity().ordinal());
				if (rarity < this.minRarity.get()) {
					continue;
				}
				Vec3 base = item.position();
				Gizmos.line(base, base.add(0.0, this.height.get(), 0.0), colors[rarity], 3.0F);
			}
		}
	}

	// --------------------------------------------------------------- Light Level Overlay

	public static final class LightLevelOverlay extends Module {
		public final Setting.Num radius;
		private final List<BlockPos> red = new ArrayList<>();
		private final List<BlockPos> yellow = new ArrayList<>();
		private int timer;

		public LightLevelOverlay() {
			super("lightleveloverlay", "Light Level Overlay", "Mark blocks where mobs can spawn", Category.VISUAL, false);
			this.radius = this.add(new Setting.Num("radius", "Radius", 12, 4, 24, 1));
		}

		@Override
		public void tick() {
			if (--this.timer > 0) {
				return;
			}
			this.timer = 10;
			this.red.clear();
			this.yellow.clear();
			LocalPlayer p = this.mc.player;
			Level level = this.mc.level;
			if (p == null || level == null) {
				return;
			}
			int r = this.radius.asInt();
			BlockPos center = p.blockPosition();
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					for (int dy = -6; dy <= 6; dy++) {
						pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
						below.set(pos.getX(), pos.getY() - 1, pos.getZ());
						BlockState state = level.getBlockState(pos);
						if (!state.getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()) {
							continue;
						}
						BlockState ground = level.getBlockState(below);
						if (!ground.isFaceSturdy(level, below, Direction.UP)) {
							continue;
						}
						if (level.getBrightness(LightLayer.BLOCK, pos) > 0) {
							continue;
						}
						if (level.getBrightness(LightLayer.SKY, pos) > 7) {
							this.yellow.add(pos.immutable());
						} else {
							this.red.add(pos.immutable());
						}
						if (this.red.size() + this.yellow.size() > 3000) {
							return;
						}
					}
				}
			}
		}

		public void emit() {
			for (BlockPos p : this.red) {
				Gizmos.cuboid(new AABB(p.getX() + 0.1, p.getY(), p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 0.02, p.getZ() + 0.9), GizmoStyle.fill(0x80FF2020));
			}
			for (BlockPos p : this.yellow) {
				Gizmos.cuboid(new AABB(p.getX() + 0.1, p.getY(), p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 0.02, p.getZ() + 0.9), GizmoStyle.fill(0x80FFDD20));
			}
		}

		@Override
		protected void onDisable() {
			this.red.clear();
			this.yellow.clear();
		}
	}

	// --------------------------------------------------------------- Mob Overlay

	public static final class MobOverlay extends Module {
		public final Setting.Color color;
		public final Setting.Num range;

		public MobOverlay() {
			super("moboverlay", "Mob Overlay", "Outline hostile mobs", Category.VISUAL, false);
			this.color = this.add(new Setting.Color("color", "Outline Color", 0xFFFF5555));
			this.range = this.add(new Setting.Num("range", "Range", 32, 8, 96, 8));
		}

		public void emit() {
			if (this.mc.level == null || this.mc.player == null) {
				return;
			}
			double r2 = this.range.get() * this.range.get();
			for (Entity e : this.mc.level.entitiesForRendering()) {
				if (e instanceof Enemy && e.isAlive() && e.distanceToSqr(this.mc.player) <= r2) {
					Gizmos.cuboid(e.getBoundingBox(), GizmoStyle.stroke(this.color.argb(), 2.0F));
				}
			}
		}
	}

	// --------------------------------------------------------------- Waypoints

	public static final class Waypoints extends Module {
		static final class Waypoint {
			String server;
			String dimension;
			String name;
			int x;
			int y;
			int z;
		}

		public final Setting.Key addKey;
		public final Setting.Key removeKey;
		public final Setting.Bool deathWaypoints;
		public final Setting.Bool showDistance;
		private final List<Waypoint> waypoints = new ArrayList<>();
		private boolean wasDead;

		public Waypoints() {
			super("waypoints", "Waypoints", "Mark places and see them through walls", Category.UTILITY, false);
			this.addKey = this.add(new Setting.Key("addKey", "Add Waypoint Key", 66)); // B
			this.removeKey = this.add(new Setting.Key("removeKey", "Remove Nearest Key", -1));
			this.deathWaypoints = this.add(new Setting.Bool("deathWaypoints", "Death Waypoints", true));
			this.showDistance = this.add(new Setting.Bool("showDistance", "Show Distance", true));
		}

		private String serverKey() {
			ServerData d = this.mc.getCurrentServer();
			return d != null && d.ip != null ? d.ip : "singleplayer";
		}

		private String dimension() {
			return this.mc.level == null ? "" : this.mc.level.dimension().identifier().toString();
		}

		private void addAt(String name, BlockPos pos) {
			Waypoint w = new Waypoint();
			w.server = this.serverKey();
			w.dimension = this.dimension();
			w.name = name;
			w.x = pos.getX();
			w.y = pos.getY();
			w.z = pos.getZ();
			this.waypoints.add(w);
			DawnClient.markDirty();
		}

		private int countHere() {
			int n = 0;
			for (Waypoint w : this.waypoints) {
				if (w.server.equals(this.serverKey())) {
					n++;
				}
			}
			return n;
		}

		@Override
		public boolean onKey(int key, int action) {
			LocalPlayer p = this.mc.player;
			if (action != 1 || p == null) {
				return false;
			}
			if (this.addKey.matches(key)) {
				String name = "Waypoint " + (this.countHere() + 1);
				this.addAt(name, p.blockPosition());
				this.mc.gui.hud.setOverlayMessage(Component.literal("Added " + name), false);
				return true;
			}
			if (this.removeKey.matches(key)) {
				Waypoint nearest = null;
				double best = Double.MAX_VALUE;
				for (Waypoint w : this.waypoints) {
					if (!w.server.equals(this.serverKey()) || !w.dimension.equals(this.dimension())) {
						continue;
					}
					double d = p.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5);
					if (d < best) {
						best = d;
						nearest = w;
					}
				}
				if (nearest != null) {
					this.waypoints.remove(nearest);
					DawnClient.markDirty();
					this.mc.gui.hud.setOverlayMessage(Component.literal("Removed " + nearest.name), false);
				}
				return true;
			}
			return false;
		}

		@Override
		public void tick() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				this.wasDead = false;
				return;
			}
			boolean dead = p.isDeadOrDying();
			if (dead && !this.wasDead && this.deathWaypoints.on()) {
				this.addAt("Death", p.blockPosition());
			}
			this.wasDead = dead;
		}

		public void emit() {
			LocalPlayer p = this.mc.player;
			if (p == null) {
				return;
			}
			String server = this.serverKey();
			String dim = this.dimension();
			for (Waypoint w : this.waypoints) {
				if (!w.server.equals(server) || !w.dimension.equals(dim)) {
					continue;
				}
				Vec3 base = new Vec3(w.x + 0.5, w.y, w.z + 0.5);
				int color = "Death".equals(w.name) ? 0xFFFF5555 : 0xFFFF8A3D;
				Gizmos.line(base, base.add(0.0, 64.0, 0.0), color & 0x80FFFFFF, 3.0F);
				String label = w.name;
				if (this.showDistance.on()) {
					label += " (" + (int)Math.sqrt(p.distanceToSqr(base)) + "m)";
				}
				Gizmos.billboardText(label, base.add(0.0, 2.5, 0.0), TextGizmo.Style.forColorAndCentered(color)).setAlwaysOnTop();
			}
		}

		@Override
		public JsonObject save() {
			JsonObject o = super.save();
			JsonArray arr = new JsonArray();
			for (Waypoint w : this.waypoints) {
				JsonObject j = new JsonObject();
				j.addProperty("server", w.server);
				j.addProperty("dimension", w.dimension);
				j.addProperty("name", w.name);
				j.addProperty("x", w.x);
				j.addProperty("y", w.y);
				j.addProperty("z", w.z);
				arr.add(j);
			}
			o.add("waypoints", arr);
			return o;
		}

		@Override
		public void load(JsonObject o) {
			super.load(o);
			this.waypoints.clear();
			if (o.has("waypoints") && o.get("waypoints").isJsonArray()) {
				for (JsonElement e : o.getAsJsonArray("waypoints")) {
					try {
						JsonObject j = e.getAsJsonObject();
						Waypoint w = new Waypoint();
						w.server = j.get("server").getAsString();
						w.dimension = j.get("dimension").getAsString();
						w.name = j.get("name").getAsString();
						w.x = j.get("x").getAsInt();
						w.y = j.get("y").getAsInt();
						w.z = j.get("z").getAsInt();
						this.waypoints.add(w);
					} catch (RuntimeException ignored) {
					}
				}
			}
		}

		@Override
		public void resetAll() {
			super.resetAll();
			this.waypoints.clear();
		}
	}

	// --------------------------------------------------------------- Custom F3

	public static final class CustomF3 extends Module {
		public final Setting.Bool background;
		public final Setting.Bool shadow;
		public final Setting.Color textColor;

		public CustomF3() {
			super("customf3", "Custom F3", "Customize the debug screen's look", Category.UTILITY, false);
			this.background = this.add(new Setting.Bool("background", "Background", false));
			this.shadow = this.add(new Setting.Bool("shadow", "Text Shadow", true));
			this.textColor = this.add(new Setting.Color("textColor", "Text Color", 0xFFE0E0E0));
		}
	}
}

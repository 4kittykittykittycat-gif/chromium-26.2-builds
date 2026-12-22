package net.lunar.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.json.JSONObject;

/** Batch 7: 1.7 visuals, freecam, item tweaks and the last QoL features. */
public final class LegacyModules {
	private LegacyModules() {
	}

	/** Lunar's ONE_SEVEN_ITEMS_LEGACY: held items sit where they did in 1.7. */
	public static final class OneSevenItemsLegacy extends Module {
		public OneSevenItemsLegacy() {
			super("ONE_SEVEN_ITEMS_LEGACY", "1.7 Items (Legacy)", "Held items sit closer and larger, like in 1.7.", ModuleCategory.PVP, false);
		}

		public void apply(PoseStack pose, boolean mainHand) {
			float side = mainHand ? 1f : -1f;
			pose.translate(0.08f * side, 0.02f, 0.06f);
			pose.mulPose(Axis.YP.rotationDegrees(-6f * side));
			pose.scale(1.12f, 1.12f, 1.12f);
		}
	}

	/** Lunar's ONE_SEVEN_ITEMS_MODERN: a subtler version of the 1.7 item position. */
	public static final class OneSevenItemsModern extends Module {
		public OneSevenItemsModern() {
			super("ONE_SEVEN_ITEMS_MODERN", "1.7 Items (Modern)", "A lighter 1.7-style held item position.", ModuleCategory.PVP, false);
		}

		public void apply(PoseStack pose, boolean mainHand) {
			float side = mainHand ? 1f : -1f;
			pose.translate(0.04f * side, 0.01f, 0.03f);
			pose.scale(1.05f, 1.05f, 1.05f);
		}
	}

	/** Lunar's ONE_SEVEN_ANIMATIONS_LEGACY: swing your arm while eating, drinking or drawing a bow. */
	public static final class OneSevenAnimationsLegacy extends Module {
		public OneSevenAnimationsLegacy() {
			super("ONE_SEVEN_ANIMATIONS_LEGACY", "1.7 Animations (Legacy)", "Attack clicks still swing your arm while you use an item, like 1.7 block-hitting.", ModuleCategory.PVP, false);
		}

		public void swing(LocalPlayer p) {
			if (!p.swinging || p.swingTime >= 3 || p.swingTime < 0) {
				p.swingTime = -1;
				p.swinging = true;
				p.swingingArm = InteractionHand.MAIN_HAND;
			}
		}
	}

	/** Lunar's ONE_SEVEN_ANIMATIONS_MODERN: no held-item dip after attacking (pre-1.9 feel). */
	public static final class OneSevenAnimationsModern extends Module {
		public OneSevenAnimationsModern() {
			super("ONE_SEVEN_ANIMATIONS_MODERN", "1.7 Animations (Modern)", "Your held item no longer dips down after every attack.", ModuleCategory.PVP, false);
		}
	}

	/** Lunar's ONE_SEVEN_VISUALS: instant sneak camera, like 1.7. */
	public static final class OneSevenVisuals extends Module {
		public OneSevenVisuals() {
			super("ONE_SEVEN_VISUALS", "1.7 Visuals", "The camera drops instantly when you sneak, like in 1.7.", ModuleCategory.VISUAL, false);
		}
	}

	/** Lunar's ITEM_CUSTOMIZER: rotate the item in your hand. */
	public static final class ItemCustomizer extends Module {
		private final NumberSetting yaw = add(new NumberSetting("yaw", "Rotate Y (degrees)", 0, -90, 90, 5));
		private final NumberSetting pitch = add(new NumberSetting("pitch", "Rotate X (degrees)", 0, -90, 90, 5));
		private final NumberSetting roll = add(new NumberSetting("roll", "Rotate Z (degrees)", 0, -90, 90, 5));

		public ItemCustomizer() {
			super("ITEM_CUSTOMIZER", "Item Customizer", "Rotate the item in your hand to any angle.", ModuleCategory.VISUAL, false);
		}

		public void apply(PoseStack pose, boolean mainHand) {
			float side = mainHand ? 1f : -1f;
			pose.mulPose(Axis.YP.rotationDegrees(yaw.getFloat() * side));
			pose.mulPose(Axis.XP.rotationDegrees(pitch.getFloat()));
			pose.mulPose(Axis.ZP.rotationDegrees(roll.getFloat() * side));
		}
	}

	/** Lunar's SHINY_POTS: potions get the enchantment glint. */
	public static final class ShinyPots extends Module {
		public ShinyPots() {
			super("SHINY_POTS", "Shiny Pots", "Potions get the shiny enchantment effect.", ModuleCategory.VISUAL, false);
		}

		public boolean foil(ItemStack s) {
			String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
			return path.equals("potion") || path.equals("splash_potion") || path.equals("lingering_potion");
		}
	}

	/** Lunar's UHC_OVERLAY: golden apples, gold and heads drop bigger so they're easy to spot. */
	public static final class UhcOverlay extends Module {
		private final NumberSetting size = add(new NumberSetting("size", "Scale", 2.0, 1.0, 4.0, 0.25));

		public UhcOverlay() {
			super("UHC_OVERLAY", "UHC Overlay", "Golden apples, gold and heads on the ground are drawn bigger.", ModuleCategory.VISUAL, false);
		}

		public float scaleFor(ItemStack s) {
			String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
			boolean uhc = path.equals("golden_apple") || path.equals("enchanted_golden_apple") || path.equals("gold_ingot")
					|| path.equals("gold_nugget") || path.equals("player_head") || path.equals("gold_block") || path.equals("golden_carrot");
			return uhc ? size.getFloat() : 1f;
		}
	}

	/** Lunar's SPECLOOK: freecam (singleplayer only). Hold-toggle with the Speclook key. */
	public static final class Speclook extends Module {
		private final NumberSetting speed = add(new NumberSetting("speed", "Fly Speed", 0.6, 0.1, 3.0, 0.1));
		private boolean active;
		private Vec3 pos;
		private Vec3 prevPos;
		private float yaw;
		private float pitch;
		private CameraType previous;

		public Speclook() {
			super("SPECLOOK", "Speclook", "Freecam: fly the camera away from your body (singleplayer only). Press the Speclook key to toggle.", ModuleCategory.VISUAL, false);
		}

		@Override
		public void onTick() {
			while (Lunar.keys().speclook.consumeClick()) {
				if (active) {
					stop();
				} else if (mc.player != null && mc.hasSingleplayerServer()) {
					active = true;
					pos = mc.player.getEyePosition();
					prevPos = pos;
					yaw = mc.player.getYRot();
					pitch = mc.player.getXRot();
					previous = mc.options.getCameraType();
					mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				}
			}
			if (!active) {
				return;
			}
			if (mc.player == null || !mc.hasSingleplayerServer()) {
				stop();
				return;
			}
			prevPos = pos;
			var o = mc.options;
			double f = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
			double s = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
			double v = (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
			double rad = Math.toRadians(yaw);
			double sin = Math.sin(rad);
			double cos = Math.cos(rad);
			double sp = speed.get();
			double dx = (-sin * f + cos * s) * sp;
			double dz = (cos * f + sin * s) * sp;
			pos = pos.add(dx, v * sp, dz);
		}

		private void stop() {
			active = false;
			if (previous != null) {
				mc.options.setCameraType(previous);
				previous = null;
			}
		}

		@Override
		protected void onDisable() {
			if (active) {
				stop();
			}
		}

		public boolean active() {
			return active && isEnabled();
		}

		public Vec3 position(float partialTicks) {
			return prevPos.lerp(pos, partialTicks);
		}

		public void turn(double xo, double yo) {
			yaw += (float) xo * 0.15f;
			pitch = Math.max(-90f, Math.min(90f, pitch + (float) yo * 0.15f));
		}

		public float yaw() {
			return yaw;
		}

		public float pitch() {
			return pitch;
		}
	}

	/** Lunar's SERVER_COMMAND_CONFIG: what to do when a server asks to run a command for you. */
	public static final class ServerCommandConfig extends Module {
		private final ModeSetting mode = add(new ModeSetting("mode", "Unrecognized Commands", "Ask", "Ask", "Always Allow", "Always Deny"));

		public ServerCommandConfig() {
			super("SERVER_COMMAND_CONFIG", "Server Command Config", "Choose whether commands a server asks you to run are always allowed, always denied, or asked about.", ModuleCategory.SERVER, false);
		}

		/** @return 0 = ask (vanilla), 1 = allow, 2 = deny. */
		public int decision() {
			return mode.is("Always Allow") ? 1 : mode.is("Always Deny") ? 2 : 0;
		}
	}

	/** Lunar's SLOT_BINDING: bind an inventory slot to a hotbar slot; shift-click swaps them. */
	public static final class SlotBinding extends Module {
		private final int[] binding = new int[36];
		private int pendingFrom = -1;

		public SlotBinding() {
			super("SLOT_BINDING", "Slot Binding", "Hover an inventory slot, press Bind Slot, then hover a hotbar slot and press it again. Shift-click the bound slot to swap.", ModuleCategory.QOL, false);
			java.util.Arrays.fill(binding, -1);
		}

		private static int invIndex(Slot slot) {
			if (slot == null || !(slot.container instanceof net.minecraft.world.entity.player.Inventory)) {
				return -1;
			}
			int i = slot.getContainerSlot();
			return i >= 0 && i < 36 ? i : -1;
		}

		public boolean onKey(net.minecraft.client.input.KeyEvent event, Slot hovered) {
			if (!Lunar.keys().bindSlot.matches(event)) {
				return false;
			}
			int i = invIndex(hovered);
			if (i < 0) {
				return true;
			}
			if (pendingFrom < 0) {
				if (i >= 9) {
					pendingFrom = i;
				} else {
					for (int k = 9; k < 36; k++) {
						if (binding[k] == i) {
							binding[k] = -1; // pressing on a bound hotbar slot clears its bindings
						}
					}
					Lunar.config().markDirty();
				}
			} else {
				if (i < 9) {
					binding[pendingFrom] = binding[pendingFrom] == i ? -1 : i;
					Lunar.config().markDirty();
				}
				pendingFrom = -1;
			}
			return true;
		}

		/** @return true when the click was turned into a swap with the bound hotbar slot. */
		public boolean onClick(Slot slot, int containerId, ContainerInput input, Player player) {
			int i = invIndex(slot);
			if (i < 9 || input != ContainerInput.QUICK_MOVE || binding[i] < 0 || mc.gameMode == null) {
				return false;
			}
			mc.gameMode.handleContainerInput(containerId, slot.index, binding[i], ContainerInput.SWAP, player);
			return true;
		}

		public int boundTo(Slot slot) {
			int i = invIndex(slot);
			return i >= 9 ? binding[i] : -1;
		}

		public boolean pending(Slot slot) {
			return pendingFrom >= 0 && invIndex(slot) == pendingFrom;
		}

		@Override
		public JSONObject save() {
			JSONObject o = super.save();
			org.json.JSONArray arr = new org.json.JSONArray();
			for (int b : binding) {
				arr.put(b);
			}
			o.put("bindings", arr);
			return o;
		}

		@Override
		public void load(JSONObject in) {
			org.json.JSONArray arr = in.optJSONArray("bindings");
			if (arr != null) {
				for (int i = 0; i < binding.length && i < arr.length(); i++) {
					binding[i] = arr.optInt(i, -1);
				}
			}
			super.load(in);
		}
	}

	/** Lunar's SCROLLABLE_TOOLTIPS: scroll long item tooltips with the mouse wheel. */
	public static final class ScrollableTooltips extends Module {
		private int offset;
		private Slot lastSlot;

		public ScrollableTooltips() {
			super("SCROLLABLE_TOOLTIPS", "Scrollable Tooltips", "Scroll over an item to read tooltips that run off the screen.", ModuleCategory.QOL, false);
		}

		public boolean onScroll(Slot hovered, double scrollY) {
			if (hovered == null || !hovered.hasItem()) {
				return false;
			}
			if (hovered != lastSlot) {
				lastSlot = hovered;
				offset = 0;
			}
			offset += (int) Math.round(scrollY * 12);
			return true;
		}

		public int offset(int tooltipHeight, int screenHeight) {
			if (lastSlot == null) {
				return 0;
			}
			int max = Math.max(0, tooltipHeight - screenHeight + 16);
			offset = Math.max(-max, Math.min(max, offset));
			return offset;
		}

		public void resetIfMoved(Slot hovered) {
			if (hovered != lastSlot) {
				lastSlot = hovered;
				offset = 0;
			}
		}
	}

	/** Lunar's FPS_DEBUG_MOD: a frame-time graph. */
	public static final class FpsDebug extends HudModule {
		private static final int N = 120;
		private final float[] ms = new float[N];
		private int head;
		private long last;

		public FpsDebug() {
			super("FPS_DEBUG_MOD", "FPS Debug", "A frame-time graph to spot stutters (taller bars are slower frames).", false, 0.60f, 0.02f);
		}

		@Override
		public int width() {
			return N + 4;
		}

		@Override
		public int height() {
			return 44;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			long now = System.nanoTime();
			if (last != 0 && !editing) {
				ms[head] = (now - last) / 1_000_000f;
				head = (head + 1) % N;
			}
			last = now;
			g.fill(0, 0, width(), height(), 0x8F000000);
			float worst = 0;
			for (int i = 0; i < N; i++) {
				float v = editing ? 16f + (i % 9) : ms[(head + i) % N];
				worst = Math.max(worst, v);
				int h = Math.min(32, Math.round(v));
				int c = v > 33f ? 0xFFFF5555 : v > 17f ? 0xFFFFFF55 : 0xFF55FF55;
				g.fill(2 + i, 40 - h, 3 + i, 40, c);
			}
			g.fill(2, 40 - 17, 2 + N, 40 - 16, 0x60FFFFFF);
			g.text(mc.font, Math.round(worst) + " ms worst", 3, 2, 0xFFFFFFFF, true);
		}
	}

	/** Lunar's LIGHT_OVERLAY: block light levels shown in the world (uses the game's light visualiser). */
	public static final class LightOverlay extends HudTweaks.DebugToggle {
		public LightOverlay() {
			super("LIGHT_OVERLAY", "Light Overlay", "Shows block light levels so you can find dark spots where mobs spawn.",
					net.minecraft.client.gui.components.debug.DebugScreenEntries.VISUALIZE_BLOCK_LIGHT_LEVELS);
		}
	}
}

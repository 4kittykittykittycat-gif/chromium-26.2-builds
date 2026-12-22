package net.lunar.client;

import net.lunar.client.config.LunarConfig;
import net.lunar.client.gui.LunarHudEditorScreen;
import net.lunar.client.gui.LunarModMenuScreen;
import net.lunar.client.module.HudModule;
import net.lunar.client.module.ModuleManager;
import net.lunar.client.modules.CombatTracker;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

/**
 * Entry point for the Lunar client layer. Game code calls the static hooks below
 * (every call site is marked with a "LUNAR" comment). Everything is lazily initialised
 * on the first client tick, after options and resources exist.
 */
public final class Lunar {
	public static final String NAME = "Lunar Client";
	public static final String VERSION = "0.1.0";

	private static boolean initialised;
	private static ModuleManager modules;
	private static LunarConfig config;
	private static LunarKeys keys;
	private static final ClickTracker CLICKS = new ClickTracker();
	private static final CombatTracker COMBAT = new CombatTracker();

	private Lunar() {
	}

	private static void init(Minecraft mc) {
		initialised = true;
		keys = new LunarKeys();
		keys.register(mc.options);
		modules = new ModuleManager();
		config = new LunarConfig(modules);
		config.load();
	}

	public static boolean ready() {
		return initialised;
	}

	public static ModuleManager modules() {
		return modules;
	}

	public static LunarConfig config() {
		return config;
	}

	public static LunarKeys keys() {
		return keys;
	}

	public static ClickTracker clicks() {
		return CLICKS;
	}

	public static CombatTracker combat() {
		return COMBAT;
	}

	// ---- hooks -------------------------------------------------------------------------

	/** Minecraft.tick(), after gui.tick(). */
	public static void onClientTick(Minecraft mc) {
		if (!initialised) {
			init(mc);
		}
		if (mc.gui.screen() == null && mc.gui.overlay() == null) {
			while (keys.openMenu.consumeClick()) {
				mc.gui.setScreen(new LunarModMenuScreen(null));
			}
			while (keys.hudEditor.consumeClick()) {
				mc.gui.setScreen(new LunarHudEditorScreen(null));
			}
		}
		COMBAT.tick(mc);
		net.lunar.client.modules.hud.KnockbackModules.TRACKER.tick(mc);
		for (var m : modules.all()) {
			if (m.isEnabled()) {
				m.onTick();
			}
		}
		config.tick();
	}

	/** Gui.extractRenderState(), right after the vanilla HUD. */
	public static void onHudRender(Minecraft mc, GuiGraphicsExtractor graphics, DeltaTracker delta) {
		if (!initialised || mc.gui.hud.isHidden()) {
			return;
		}
		if (mc.gui.screen() instanceof LevelLoadingScreen || mc.gui.screen() instanceof LunarHudEditorScreen) {
			return;
		}
		if (mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		float partial = delta.getGameTimeDeltaPartialTick(false);
		graphics.nextStratum();
		if (modules.damageTint.isEnabled()) {
			modules.damageTint.render(graphics);
		}
		for (HudModule m : modules.hud()) {
			if (m.isEnabled()) {
				m.renderAt(graphics, partial, false);
			}
		}
	}

	/** Camera.calculateFov(). */
	public static float modifyFov(float fov, float partialTicks) {
		if (!initialised) {
			return fov;
		}
		if (modules.fov.isEnabled()) {
			fov = modules.fov.apply(fov);
		}
		if (!modules.zoom.isEnabled()) {
			return fov;
		}
		return modules.zoom.modifyFov(fov, partialTicks);
	}

	/** MouseHandler.onButton(), for every press/release that reaches the game. */
	public static void onMouseButton(int button, boolean pressed) {
		if (pressed) {
			CLICKS.onPress(button);
		}
	}

	/** MouseHandler.onScroll() in-world branch. Returning true consumes the scroll. */
	public static boolean onScroll(double dy) {
		return initialised && modules.zoom.isEnabled() && modules.zoom.onScroll(dy);
	}

	/** MouseHandler.turnPlayer() sensitivity multiplier. */
	public static double mouseSensitivityScale() {
		if (!initialised || !modules.zoom.isEnabled()) {
			return 1.0;
		}
		return modules.zoom.sensitivityScale();
	}

	/** AbstractClientPlayer.getSkin(): local cosmetics (Chromium capes) on your own player. */
	public static PlayerSkin modifySkin(AbstractClientPlayer player, PlayerSkin skin) {
		if (!initialised || !modules.capes.isEnabled() || player != Minecraft.getInstance().player) {
			return skin;
		}
		return modules.capes.apply(skin);
	}

	/** MultiPlayerGameMode.attack(), before the packet is sent. */
	public static void onAttack(Player player, Entity target) {
		if (initialised) {
			COMBAT.onAttack(player, target);
			if (modules.particles.isEnabled()) {
				modules.particles.onAttack(target);
			}
		}
	}

	/** MouseHandler.turnPlayer(). Returning true means freelook used the movement. */
	public static boolean onTurn(double xo, double yo) {
		if (!initialised) {
			return false;
		}
		if (modules.speclook.active()) {
			modules.speclook.turn(xo, yo);
			return true;
		}
		if (!modules.freelook.active()) {
			return false;
		}
		modules.freelook.turn(xo, yo);
		return true;
	}

	/** Camera.alignWithEntity(): free camera yaw while freelook is held. */
	public static float cameraYaw(float vanilla) {
		if (initialised && modules.speclook.active()) {
			return modules.speclook.yaw();
		}
		return initialised && modules.freelook.active() ? modules.freelook.yaw() : vanilla;
	}

	/** Camera.alignWithEntity(): free camera pitch while freelook is held. */
	public static float cameraPitch(float vanilla) {
		if (initialised && modules.speclook.active()) {
			return modules.speclook.pitch();
		}
		return initialised && modules.freelook.active() ? modules.freelook.pitch() : vanilla;
	}

	/** LightmapRenderStateExtractor: brightness option (Fullbright). */
	public static float modifyGamma(float vanilla) {
		return initialised && modules.fullbright.isEnabled() ? modules.fullbright.gamma(vanilla) : vanilla;
	}

	/** GameRenderer.bobHurt(): multiplier on the damage tilt (Hurt Cam). */
	public static float hurtCamScale() {
		return initialised && modules.hurtCam.isEnabled() ? modules.hurtCam.scale() : 1f;
	}

	/** ClientLevel.getRainLevel(): client-side weather (Weather Changer). */
	public static float modifyRain(float vanilla) {
		return initialised && modules.weather.isEnabled() ? modules.weather.rainLevel(vanilla) : vanilla;
	}

	/** Hud.extract*(): true skips that vanilla HUD part. */
	public static boolean cancelHud(String part) {
		if (!initialised) {
			return false;
		}
		switch (part) {
			case "bossbar":
				return modules.bossbar.hidden();
			case "title":
				return modules.titles.hidden();
			case "actionbar":
				return modules.actionBar.hidden();
			case "scoreboard":
				return modules.scoreboard.hidden();
			case "effects":
				return modules.potionEffects.hidesVanilla();
			case "vignette":
				return modules.overlayMod.isEnabled() && modules.overlayMod.vignette.get();
			case "locator":
				return modules.locatorBar.hidden();
			case "portal":
				return modules.overlayMod.isEnabled() && modules.overlayMod.portal.get();
			default:
				return false;
		}
	}

	/** Hud.extractCrosshair(): true when Lunar drew (or hid) the crosshair. */
	public static boolean renderCrosshair(GuiGraphicsExtractor graphics) {
		return initialised && modules.crosshair.isEnabled() && modules.crosshair.render(graphics);
	}

	/** LocalPlayer.drop(): true blocks the drop (Item Drop Protection). */
	public static boolean cancelDrop(net.minecraft.world.item.ItemStack held) {
		return initialised && modules.dropProtection.isEnabled() && modules.dropProtection.block(held);
	}

	// ---- batch 5 hooks ---------------------------------------------------------------

	private static net.minecraft.client.gui.components.EditBox searchBox;

	/** ChatComponent.addMessage(): timestamps, nick hider, auto text actions. */
	public static net.minecraft.network.chat.Component onChatMessage(net.minecraft.network.chat.Component msg) {
		if (!initialised) {
			return msg;
		}
		if (modules.autoTextActions.isEnabled()) {
			modules.autoTextActions.onChat(msg);
		}
		if (modules.nickHider.isEnabled()) {
			msg = modules.nickHider.apply(msg);
		}
		if (modules.chat.isEnabled()) {
			msg = modules.chat.apply(msg);
		}
		return msg;
	}

	/** PlayerTabOverlay.extractPingIcon(): true when Lunar drew a ping number instead. */
	public static boolean renderTabPing(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, net.minecraft.client.multiplayer.PlayerInfo info) {
		if (!initialised || !modules.tab.isEnabled()) {
			return false;
		}
		modules.tab.renderPing(g, slotWidth, xo, yo, info);
		return true;
	}

	/** LivingEntityRenderer.shouldShowName(): your own nametag in third person. */
	public static boolean showOwnNametag(Entity entity) {
		return initialised && modules.nametag.isEnabled() && modules.nametag.showOwn(entity);
	}

	/** LevelRenderer block outline colour. */
	public static int blockOutlineColor(int vanilla) {
		return initialised && modules.blockOutline.isEnabled() ? modules.blockOutline.color() : vanilla;
	}

	/** FogRenderer: render-distance fog. */
	public static void modifyFog(net.minecraft.client.renderer.fog.FogData fog) {
		if (initialised && modules.fog.isEnabled()) {
			modules.fog.apply(fog);
		}
	}

	/** ItemInHandRenderer, inside its pushPose(): held item position/scale. */
	public static void transformHeldItem(com.mojang.blaze3d.vertex.PoseStack pose, boolean mainHand, net.minecraft.world.item.ItemStack held) {
		if (!initialised) {
			return;
		}
		if (modules.heldItems.isEnabled()) {
			modules.heldItems.apply(pose, mainHand);
		}
		if (modules.shields.isEnabled()) {
			modules.shields.apply(pose, held);
		}
		if (modules.oneSevenItemsLegacy.isEnabled()) {
			modules.oneSevenItemsLegacy.apply(pose, mainHand);
		} else if (modules.oneSevenItemsModern.isEnabled()) {
			modules.oneSevenItemsModern.apply(pose, mainHand);
		}
		if (modules.itemCustomizer.isEnabled()) {
			modules.itemCustomizer.apply(pose, mainHand);
		}
	}

	/** LivingEntityRenderer.getOverlayCoords(): no red damage flash. */
	public static boolean hideHitColor() {
		return initialised && modules.hitColor.isEnabled();
	}

	/** LivingEntityRenderer, after scale(): Mob Size for non-player entities. */
	public static void scaleEntity(net.minecraft.client.renderer.entity.state.LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack pose) {
		if (initialised && modules.mobSize.isEnabled() && !(state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState)) {
			float s = modules.mobSize.scale();
			pose.scale(s, s, s);
		}
	}

	/** AbstractContainerScreen.init(): the Inventory Search box, or null. */
	public static net.minecraft.client.gui.components.EditBox inventorySearchBox(net.minecraft.client.gui.Font font, int left, int top, Object screen) {
		searchBox = null;
		if (!initialised || !modules.inventorySearch.isEnabled()
				|| screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) {
			return null;
		}
		net.minecraft.client.gui.components.EditBox box = new net.minecraft.client.gui.components.EditBox(
				font, left, Math.max(2, top - 16), 110, 13, net.minecraft.network.chat.Component.literal("Search"));
		box.setHint(net.minecraft.network.chat.Component.literal("Search..."));
		box.setValue(modules.inventorySearch.query());
		box.setResponder(modules.inventorySearch::setQuery);
		searchBox = box;
		return box;
	}

	/** AbstractContainerScreen.keyPressed(): typing goes to the search box. */
	public static boolean inventorySearchFocused() {
		return searchBox != null && searchBox.isFocused();
	}

	/** AbstractContainerScreen.keyPressed(): the Lock Slot key. */
	public static boolean onContainerKey(net.minecraft.client.input.KeyEvent event, net.minecraft.world.inventory.Slot hovered) {
		if (!initialised) {
			return false;
		}
		if (modules.slotBinding.isEnabled() && modules.slotBinding.onKey(event, hovered)) {
			return true;
		}
		return modules.slotLocking.isEnabled() && modules.slotLocking.onKey(event, hovered);
	}

	/** AbstractContainerScreen.slotClicked(): locked slots can't be used. */
	public static boolean isSlotLocked(net.minecraft.world.inventory.Slot slot) {
		return initialised && modules.slotLocking.isEnabled() && modules.slotLocking.locked(slot);
	}

	/** AbstractContainerScreen.extractRenderState(): dim search misses, mark locked slots. */
	public static void renderContainerOverlay(GuiGraphicsExtractor g, java.util.List<net.minecraft.world.inventory.Slot> slots, int left, int top,
			net.minecraft.world.inventory.Slot hovered, int mouseX, int mouseY) {
		if (!initialised) {
			return;
		}
		boolean search = modules.inventorySearch.isEnabled() && !modules.inventorySearch.query().isEmpty();
		boolean locking = modules.slotLocking.isEnabled();
		g.nextStratum();
		for (net.minecraft.world.inventory.Slot slot : slots) {
			int x = left + slot.x;
			int y = top + slot.y;
			decorateSlot(g, slot.getItem(), x, y);
			if (search && !modules.inventorySearch.matches(slot.getItem())) {
				g.fill(x, y, x + 16, y + 16, 0xC0101010);
			}
			if (locking && modules.slotLocking.locked(slot)) {
				g.outline(x - 1, y - 1, 18, 18, 0xFFFF5555);
			}
		}
		if (modules.slotBinding.isEnabled()) {
			for (net.minecraft.world.inventory.Slot slot : slots) {
				int bound = modules.slotBinding.boundTo(slot);
				if (bound >= 0) {
					net.lunar.client.modules.ItemDecorModules.cornerPublic(g, mc(), Integer.toString(bound + 1), left + slot.x, top + slot.y);
				}
				if (modules.slotBinding.pending(slot)) {
					g.outline(left + slot.x - 1, top + slot.y - 1, 18, 18, 0xFF55FFFF);
				}
			}
		}
		if (modules.scrollTooltips.isEnabled()) {
			modules.scrollTooltips.resetIfMoved(hovered);
		}
		if (hovered != null && modules.shulkerPreview.isEnabled() && hovered.hasItem()) {
			modules.shulkerPreview.render(g, hovered.getItem(), mouseX, mouseY);
		}
	}

	// ---- batch 6 hooks ---------------------------------------------------------------

	private static void decorateSlot(GuiGraphicsExtractor g, net.minecraft.world.item.ItemStack stack, int x, int y) {
		if (stack.isEmpty()) {
			return;
		}
		if (modules.tiers.isEnabled()) {
			modules.tiers.decorate(g, stack, x, y);
		}
		if (modules.potionQuick.isEnabled()) {
			modules.potionQuick.decorate(g, stack, x, y);
		}
		if (modules.enchantText.isEnabled()) {
			modules.enchantText.decorate(g, stack, x, y);
		}
	}

	/** Hud hotbar: begin (inside a pushed matrix) — Hotbar Customizer transform. */
	public static void transformHotbar(GuiGraphicsExtractor g) {
		if (initialised && modules.hotbar.isEnabled()) {
			modules.hotbar.transform(g);
		}
	}

	/** Hud hotbar: after vanilla drew it — key overlay and slot decorations. */
	public static void decorateHotbar(GuiGraphicsExtractor g) {
		if (!initialised || mc().player == null) {
			return;
		}
		if (modules.hotbarKeys.isEnabled()) {
			modules.hotbarKeys.render(g);
		}
		if (modules.tiers.isEnabled() || modules.potionQuick.isEnabled() || modules.enchantText.isEnabled()) {
			int left = g.guiWidth() / 2 - 91;
			int y = g.guiHeight() - 19;
			for (int i = 0; i < 9; i++) {
				decorateSlot(g, mc().player.getInventory().getItem(i), left + i * 20 + 3, y);
			}
		}
	}

	private static Minecraft mc() {
		return Minecraft.getInstance();
	}

	/** EntityRenderer.shouldShowName(): TNT gets a nametag for its countdown. */
	public static boolean forceNameTag(Entity entity) {
		return initialised && modules.tntCountdown.isEnabled() && net.lunar.client.modules.RenderModules.isTnt(entity);
	}

	/** EntityRenderer: the nametag text (TNT fuse, ping on players). */
	public static net.minecraft.network.chat.Component modifyNameTag(Entity entity, net.minecraft.network.chat.Component tag) {
		if (!initialised) {
			return tag;
		}
		if (modules.tntCountdown.isEnabled() && entity instanceof net.minecraft.world.entity.item.PrimedTnt tnt) {
			return modules.tntCountdown.tag(tnt);
		}
		if (modules.pingNametag.isEnabled() && entity instanceof AbstractClientPlayer p) {
			return modules.pingNametag.apply(p, tag);
		}
		return tag;
	}

	/** ItemEntityRenderer: bob height (Item Physics keeps items on the ground). */
	public static float droppedItemBob(float vanilla) {
		return initialised && modules.itemPhysics.isEnabled() ? 0.0f : vanilla;
	}

	/** ItemEntityRenderer: after the spin rotation. */
	public static void transformDroppedItem(com.mojang.blaze3d.vertex.PoseStack pose, float spin, float cameraYaw, float extraScale) {
		if (initialised) {
			net.lunar.client.modules.RenderModules.transformDroppedItem(pose, spin, modules.itemPhysics, modules.droppedItems, modules.twoDItems, cameraYaw);
			if (extraScale != 1f) {
				pose.scale(extraScale, extraScale, extraScale);
			}
		}
	}

	/** SoundManager.play(): Sound Changer mutes. */
	public static boolean muteSound(net.minecraft.client.resources.sounds.SoundInstance sound) {
		return initialised && modules.soundChanger.isEnabled() && modules.soundChanger.muted(sound);
	}

	/** Screen.extractBackground(): Inventory Mod's "no background darkening". */
	public static boolean skipScreenBackground(Object screen) {
		return initialised && modules.inventoryMod.isEnabled() && modules.inventoryMod.noBackground.get()
				&& screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>;
	}

	/** ItemInHandRenderer.tick(): Held Item Animations removes the re-equip dip. */
	public static boolean noEquipAnimation() {
		return initialised && modules.heldAnimations.isEnabled();
	}

	/** AbstractContainerScreen.extractRenderState(): opening animation (inside a pushed matrix). */
	public static void animateContainer(GuiGraphicsExtractor g, Object screen) {
		if (initialised && modules.containerAnimations.isEnabled()) {
			modules.containerAnimations.begin(g, screen);
		}
	}

	/** Hud debug overlay scale (F3 Display). */
	public static float f3Scale() {
		return initialised && modules.f3.isEnabled() ? modules.f3.scale() : 1f;
	}

	// ---- batch 7 hooks ---------------------------------------------------------------

	/** CuboidItemModelWrapper: Shiny Pots glint. */
	public static boolean forceFoil(net.minecraft.world.item.ItemStack stack) {
		return initialised && modules.shinyPots.isEnabled() && modules.shinyPots.foil(stack);
	}

	/** ItemEntityRenderer.extractRenderState(): UHC Overlay scale for this dropped item. */
	public static float droppedItemScale(net.minecraft.world.item.ItemStack stack) {
		return initialised && modules.uhcOverlay.isEnabled() ? modules.uhcOverlay.scaleFor(stack) : 1f;
	}

	/** Camera eye height: 1.7 Visuals instant sneak. */
	public static boolean instantSneak() {
		return initialised && modules.oneSevenVisuals.isEnabled();
	}

	/** Camera.setup(): Speclook (freecam) position, or null. */
	public static net.minecraft.world.phys.Vec3 freecamPosition(float partialTicks) {
		return initialised && modules.speclook.active() ? modules.speclook.position(partialTicks) : null;
	}

	/** KeyboardInput.tick(): the player stands still while Speclook flies the camera. */
	public static boolean freecamActive() {
		return initialised && modules.speclook.active();
	}

	/** ClientPacketListener: 0 ask, 1 always allow, 2 always deny (Server Command Config). */
	public static int serverCommandDecision() {
		return initialised && modules.serverCommands.isEnabled() ? modules.serverCommands.decision() : 0;
	}

	/** Minecraft.handleKeybinds(): attack clicks while using an item (1.7 Animations Legacy). */
	public static void onAttackWhileUsing(net.minecraft.client.player.LocalPlayer player) {
		if (initialised && modules.oneSevenAnimLegacy.isEnabled()) {
			modules.oneSevenAnimLegacy.swing(player);
		}
	}

	/** ItemInHandRenderer.tick(): no held-item dip after attacks (1.7 Animations Modern). */
	public static boolean noAttackDip() {
		return initialised && modules.oneSevenAnimModern.isEnabled();
	}

	/** AbstractContainerScreen.slotClicked(): Slot Binding shift-click swap. */
	public static boolean onSlotClick(net.minecraft.world.inventory.Slot slot, int containerId, net.minecraft.world.inventory.ContainerInput input) {
		return initialised && modules.slotBinding.isEnabled() && mc().player != null
				&& modules.slotBinding.onClick(slot, containerId, input, mc().player);
	}

	/** AbstractContainerScreen.mouseScrolled(): Scrollable Tooltips. */
	public static boolean onTooltipScroll(net.minecraft.world.inventory.Slot hovered, double scrollY) {
		return initialised && modules.scrollTooltips.isEnabled() && modules.scrollTooltips.onScroll(hovered, scrollY);
	}

	/** GuiGraphicsExtractor tooltip y offset (Scrollable Tooltips). */
	public static int tooltipScrollOffset(int tooltipHeight, int screenHeight) {
		return initialised && modules.scrollTooltips.isEnabled() ? modules.scrollTooltips.offset(tooltipHeight, screenHeight) : 0;
	}

	// ---- batch 8 hooks ---------------------------------------------------------------

	/** ClientClockManager.getTotalTicks(): Time Changer pins the overworld clock's time of day. */
	public static long modifyClockTicks(net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock> definition, long totalTicks) {
		if (!initialised || !modules.timeChanger.isEnabled() || !definition.is(net.minecraft.world.clock.WorldClocks.OVERWORLD)) {
			return totalTicks;
		}
		long dayBase = Math.floorDiv(totalTicks, 24000L) * 24000L;
		return dayBase + Math.floorMod(modules.timeChanger.time(), 24000L);
	}

	/** GameRenderer, after vanilla post effects: Color Saturation then Motion Blur. */
	public static void applyPostEffects(net.minecraft.client.renderer.ShaderManager shaders,
			com.mojang.blaze3d.pipeline.RenderTarget main, com.mojang.blaze3d.resource.GraphicsResourceAllocator pool) {
		if (!initialised) {
			return;
		}
		if (modules.colorSaturation.isEnabled()) {
			applyPost(shaders, main, pool, modules.colorSaturation.effect());
		}
		if (modules.motionBlur.isEnabled()) {
			applyPost(shaders, main, pool, modules.motionBlur.effect());
		}
	}

	private static void applyPost(net.minecraft.client.renderer.ShaderManager shaders, com.mojang.blaze3d.pipeline.RenderTarget main,
			com.mojang.blaze3d.resource.GraphicsResourceAllocator pool, net.minecraft.resources.Identifier id) {
		try {
			net.minecraft.client.renderer.PostChain chain = shaders.getOptionalPostChain(id, net.minecraft.client.renderer.LevelTargetBundle.MAIN_TARGETS);
			if (chain != null) {
				chain.process(main, pool);
			}
		} catch (RuntimeException ignored) {
			// a shader the browser rejects just leaves the frame unchanged
		}
	}

	// ---- main menu ---------------------------------------------------------------------

	private static final int SNOW = 140;
	private static final float[] SNOW_X = new float[SNOW];
	private static final float[] SNOW_Y = new float[SNOW];
	private static final float[] SNOW_SPEED = new float[SNOW];
	private static final float[] SNOW_DRIFT = new float[SNOW];
	private static long snowLast;
	private static boolean snowSeeded;

	/** TitleScreen, after the panorama: falling snow over Lunar's Christmas panorama. */
	public static void renderTitleBackground(GuiGraphicsExtractor g, int width, int height) {
		if (!snowSeeded) {
			java.util.Random rnd = new java.util.Random(1337L);
			for (int i = 0; i < SNOW; i++) {
				SNOW_X[i] = rnd.nextFloat();
				SNOW_Y[i] = rnd.nextFloat();
				SNOW_SPEED[i] = 0.03f + rnd.nextFloat() * 0.07f;
				SNOW_DRIFT[i] = (rnd.nextFloat() - 0.5f) * 0.02f;
			}
			snowSeeded = true;
		}
		long now = System.currentTimeMillis();
		float dt = snowLast == 0 ? 0f : Math.min(0.1f, (now - snowLast) / 1000f);
		snowLast = now;
		g.fill(0, 0, width, height, 0x30000814);
		for (int i = 0; i < SNOW; i++) {
			SNOW_Y[i] += SNOW_SPEED[i] * dt;
			SNOW_X[i] += (SNOW_DRIFT[i] + (float) Math.sin((now / 1000.0) + i) * 0.004f) * dt;
			if (SNOW_Y[i] > 1.02f) {
				SNOW_Y[i] = -0.02f;
				SNOW_X[i] = (i * 0.6180339f + now * 1e-6f) % 1f;
			}
			if (SNOW_X[i] < 0f) {
				SNOW_X[i] += 1f;
			} else if (SNOW_X[i] > 1f) {
				SNOW_X[i] -= 1f;
			}
			int x = (int) (SNOW_X[i] * width);
			int y = (int) (SNOW_Y[i] * height);
			int size = SNOW_SPEED[i] > 0.07f ? 2 : 1;
			int alpha = SNOW_SPEED[i] > 0.07f ? 0xE0 : 0x90;
			g.fill(x, y, x + size, y + size, (alpha << 24) | 0xFFFFFF);
		}
	}

	/** TitleScreen: Lunar wordmark instead of the Minecraft logo. Returns true when drawn. */
	public static final String CREDIT = "Lunar Client port made by maz_35";

	/** Credits screens: the port credit at the top. */
	public static void renderCreditLine(GuiGraphicsExtractor g, int width) {
		Minecraft mc = Minecraft.getInstance();
		net.lunar.client.gui.LunarTheme.centered(g, mc.font, CREDIT, width / 2, 4, 0xFFFFD86B);
	}

	/** Lunar's own FPS mod replaces Eaglercraft's compact "N fps" readout, so that one is always hidden. */
	public static boolean hideEaglerPerformanceCounter() {
		return true;
	}

	public static boolean renderTitleLogo(GuiGraphicsExtractor g, int width, int height, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		net.lunar.client.gui.LunarTheme.text(g, mc.font, CREDIT, 2, 2, 0xFFFFD86B);
		int w = 215;
		int h = 33;
		int x = (width - w) / 2;
		int y = 30;
		g.blit(net.lunar.client.gui.LunarIcons.LOGO, x, y, x + w, y + h, 0f, 1f, 0f, 1f);
		return true;
	}

	/** AbstractButton: Lunar-style buttons on the title screen. Returns true when drawn. */
	public static boolean renderLunarButton(net.minecraft.client.gui.components.AbstractButton b, GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen)
				|| b instanceof net.minecraft.client.gui.components.SpriteIconButton
				|| b instanceof net.minecraft.client.gui.components.PlainTextButton) {
			return false;
		}
		String label = b.getMessage().getString();
		if (label.isEmpty()) {
			return false;
		}
		int x = b.getX();
		int y = b.getY();
		int w = b.getWidth();
		int h = b.getHeight();
		boolean hover = b.isActive() && b.isHoveredOrFocused();
		if (hover) {
			net.lunar.client.gui.LunarTheme.roundRect(g, x - 1, y - 1, w + 2, h + 2, 6, net.lunar.client.gui.LunarTheme.ACCENT);
		}
		net.lunar.client.gui.LunarTheme.roundRect(g, x, y, w, h, 5, hover ? 0xF02A2A32 : 0xD0141418);
		int color = !b.isActive() ? 0xFF6A6A72 : (hover ? net.lunar.client.gui.LunarTheme.TEXT : 0xFFDADAE2);
		net.lunar.client.gui.LunarTheme.centered(g, mc.font, label.toUpperCase(), x + w / 2, net.lunar.client.gui.LunarTheme.textY(y, h), color);
		return true;
	}

	/** TitleScreen "Lunar Mods" button: open the mod menu before joining a world. */
	public static void openModMenu(net.minecraft.client.gui.screens.Screen parent) {
		Minecraft mc = Minecraft.getInstance();
		if (!initialised) {
			init(mc);
		}
		mc.gui.setScreen(new LunarModMenuScreen(parent));
	}
}

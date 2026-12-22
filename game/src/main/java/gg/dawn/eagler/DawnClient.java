package gg.dawn.eagler;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import gg.dawn.eagler.modules.CameraModules;
import gg.dawn.eagler.modules.CombatHudModules;
import gg.dawn.eagler.modules.ExtraModules;
import gg.dawn.eagler.modules.GameplayModules;
import gg.dawn.eagler.modules.HudModules;
import gg.dawn.eagler.modules.InterfaceModules;
import gg.dawn.eagler.modules.WorldModules;
import gg.dawn.eagler.modules.PerformanceModules;
import gg.dawn.eagler.modules.PvpModules;
import gg.dawn.eagler.modules.UtilityModules;
import gg.dawn.eagler.modules.VisualModules;
import gg.dawn.eagler.screen.DawnMenuScreen;
import gg.dawn.eagler.screen.HudEditorScreen;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.joml.Matrix3x2fStack;

/**
 * Entry point of the Dawn port. Vanilla classes call the static hook methods
 * below (each one is a single line in the patched source, standing in for one
 * of Dawn's mixins). Everything is lazily initialised on first use so no
 * change to Minecraft's start-up order is needed.
 */
public final class DawnClient {
	public static final String VERSION = "Dawn for Eaglercraft 26.2 (unofficial port)";
	private static final String STORAGE_KEY = "dawn_config";
	private static final int MENU_KEY_DEFAULT = 344; // GLFW_KEY_RIGHT_SHIFT

	private static boolean initialized;
	private static boolean initializing;
	private static boolean dirty;
	private static long lastSave;
	private static final List<Module> MODULES = new ArrayList<>();
	private static final List<HudModule> HUD = new ArrayList<>();
	private static final boolean[] HELD = new boolean[512];

	public static Setting.Key menuKey = new Setting.Key("menuKey", "Open Dawn Menu", MENU_KEY_DEFAULT);

	public static HudModules.Fps fps;
	public static HudModules.Cps cps;
	public static PvpModules.ToggleSprint toggleSprint;
	public static PvpModules.Zoom zoom;
	public static PvpModules.Perspective perspective;
	public static PvpModules.Crosshair crosshair;
	public static VisualModules.Brightness brightness;
	public static VisualModules.TimeChanger timeChanger;
	public static VisualModules.WeatherChanger weatherChanger;
	public static VisualModules.ToastControl toastControl;
	public static PerformanceModules.Performance performance;
	public static PerformanceModules.Particles particles;
	public static CombatHudModules.ComboDisplay combo;
	public static CombatHudModules.ReachDisplay reach;
	public static CombatHudModules.Mousestrokes mousestrokes;
	public static WorldModules.ItemDespawn itemDespawn;
	public static WorldModules.BlockOverlay blockOverlay;
	public static WorldModules.Nametags nametags;
	public static WorldModules.ItemPhysic itemPhysic;
	public static WorldModules.UhcOverlay uhcOverlay;
	public static WorldModules.CustomFog customFog;
	public static WorldModules.Visuals visuals;
	public static CameraModules.FovChanger fovChanger;
	public static CameraModules.Camera camera;
	public static CameraModules.ViewModel viewModel;
	public static InterfaceModules.CustomChat customChat;
	public static InterfaceModules.ChatOptions chatOptions;
	public static InterfaceModules.Scoreboard scoreboard;
	public static InterfaceModules.BossBar bossBar;
	public static InterfaceModules.TitleTweaker titleTweaker;
	public static InterfaceModules.Tablist tablist;
	public static InterfaceModules.Tooltips tooltips;
	public static InterfaceModules.Saturation saturation;
	public static InterfaceModules.ShulkerTooltips shulkerTooltips;
	public static InterfaceModules.Inventory inventory;
	public static InterfaceModules.Horses horses;
	public static GameplayModules.Totem totem;
	public static GameplayModules.DropPrevention dropPrevention;
	public static GameplayModules.Reconnect reconnect;
	public static GameplayModules.Hypixel hypixel;
	public static ExtraModules.AutohideHud autohideHud;
	public static ExtraModules.ArmorBar armorBar;
	public static ExtraModules.Hearts hearts;
	public static ExtraModules.NickHider nickHider;
	public static ExtraModules.Subtitles subtitles;
	public static ExtraModules.Screenshot screenshot;
	public static ExtraModules.PotionHelp potionHelp;
	public static ExtraModules.TeamTracker teamTracker;
	public static ExtraModules.UiScaling uiScaling;
	public static ExtraModules.CustomAdvancements customAdvancements;
	public static ExtraModules.General general;
	public static ExtraModules.Graphics graphics;
	public static ExtraModules.Animations animations;
	public static ExtraModules.MotionBlur motionBlur;
	public static ExtraModules.ColorSaturation colorSaturation;
	public static ExtraModules.DarkMode darkMode;
	public static ExtraModules.LootBeams lootBeams;
	public static ExtraModules.LightLevelOverlay lightLevel;
	public static ExtraModules.MobOverlay mobOverlay;
	public static ExtraModules.Waypoints waypoints;
	public static ExtraModules.CustomF3 customF3;

	private DawnClient() {
	}

	private static void ensureInit() {
		if (initialized || initializing) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gui == null || mc.options == null || mc.font == null) {
			return; // Too early in start-up; hooks fall back to vanilla behaviour.
		}
		initializing = true;
		try {
			register(fps = new HudModules.Fps());
			register(cps = new HudModules.Cps());
			register(new HudModules.Ping());
			register(new HudModules.Coordinates());
			register(new HudModules.Direction());
			register(new HudModules.Keystrokes());
			register(new HudModules.ArmorStatus());
			register(new HudModules.PotionEffects());
			register(new HudModules.Clock());
			register(new HudModules.ServerAddress());
			register(new HudModules.Memory());
			register(new HudModules.Playtime());
			register(new HudModules.Stopwatch());
			register(new HudModules.Tps());
			register(new HudModules.Speed());
			register(new HudModules.PackDisplay());
			register(new HudModules.DayCounter());
			register(toggleSprint = new PvpModules.ToggleSprint());
			register(zoom = new PvpModules.Zoom());
			register(perspective = new PvpModules.Perspective());
			register(crosshair = new PvpModules.Crosshair());
			register(brightness = new VisualModules.Brightness());
			register(timeChanger = new VisualModules.TimeChanger());
			register(weatherChanger = new VisualModules.WeatherChanger());
			register(toastControl = new VisualModules.ToastControl());
			register(performance = new PerformanceModules.Performance());
			register(particles = new PerformanceModules.Particles());
			register(new UtilityModules.DeathInfo());
			register(new UtilityModules.AutoText());
			// Batch 2
			register(combo = new CombatHudModules.ComboDisplay());
			register(reach = new CombatHudModules.ReachDisplay());
			register(new CombatHudModules.DamageIndicator());
			register(new CombatHudModules.BlockIndicator());
			register(new CombatHudModules.PlayerModel());
			register(mousestrokes = new CombatHudModules.Mousestrokes());
			register(new CombatHudModules.ItemCounter());
			register(new CombatHudModules.ShieldStatus());
			register(new CombatHudModules.JumpReset());
			register(new CombatHudModules.ItemInfo());
			register(new WorldModules.TntTimer());
			register(itemDespawn = new WorldModules.ItemDespawn());
			register(new WorldModules.Hitbox());
			register(blockOverlay = new WorldModules.BlockOverlay());
			register(nametags = new WorldModules.Nametags());
			register(itemPhysic = new WorldModules.ItemPhysic());
			register(uhcOverlay = new WorldModules.UhcOverlay());
			register(customFog = new WorldModules.CustomFog());
			register(visuals = new WorldModules.Visuals());
			register(new WorldModules.HitIndicator());
			register(fovChanger = new CameraModules.FovChanger());
			register(camera = new CameraModules.Camera());
			register(new CameraModules.Snaplook());
			register(new CameraModules.AutoPerspective());
			register(viewModel = new CameraModules.ViewModel());
			register(customChat = new InterfaceModules.CustomChat());
			register(chatOptions = new InterfaceModules.ChatOptions());
			register(scoreboard = new InterfaceModules.Scoreboard());
			register(bossBar = new InterfaceModules.BossBar());
			register(titleTweaker = new InterfaceModules.TitleTweaker());
			register(tablist = new InterfaceModules.Tablist());
			register(tooltips = new InterfaceModules.Tooltips());
			register(saturation = new InterfaceModules.Saturation());
			register(shulkerTooltips = new InterfaceModules.ShulkerTooltips());
			register(inventory = new InterfaceModules.Inventory());
			register(horses = new InterfaceModules.Horses());
			register(totem = new GameplayModules.Totem());
			register(dropPrevention = new GameplayModules.DropPrevention());
			register(reconnect = new GameplayModules.Reconnect());
			register(hypixel = new GameplayModules.Hypixel());
			// Batch 3
			register(new ExtraModules.AttackIndicator());
			register(autohideHud = new ExtraModules.AutohideHud());
			register(armorBar = new ExtraModules.ArmorBar());
			register(hearts = new ExtraModules.Hearts());
			register(nickHider = new ExtraModules.NickHider());
			register(subtitles = new ExtraModules.Subtitles());
			register(screenshot = new ExtraModules.Screenshot());
			register(potionHelp = new ExtraModules.PotionHelp());
			register(teamTracker = new ExtraModules.TeamTracker());
			register(uiScaling = new ExtraModules.UiScaling());
			register(new ExtraModules.Elytras());
			register(new ExtraModules.KeybindSearch());
			register(customAdvancements = new ExtraModules.CustomAdvancements());
			register(general = new ExtraModules.General());
			register(graphics = new ExtraModules.Graphics());
			register(animations = new ExtraModules.Animations());
			register(new ExtraModules.Glint());
			register(motionBlur = new ExtraModules.MotionBlur());
			register(colorSaturation = new ExtraModules.ColorSaturation());
			register(darkMode = new ExtraModules.DarkMode());
			register(lootBeams = new ExtraModules.LootBeams());
			register(lightLevel = new ExtraModules.LightLevelOverlay());
			register(mobOverlay = new ExtraModules.MobOverlay());
			register(waypoints = new ExtraModules.Waypoints());
			register(customF3 = new ExtraModules.CustomF3());
			load();
			initialized = true;
		} finally {
			initializing = false;
		}
	}

	/** Initialises Dawn if the game is ready; false means "behave like vanilla". */
	private static boolean ready() {
		ensureInit();
		return initialized;
	}

	private static void register(Module module) {
		MODULES.add(module);
		if (module instanceof HudModule hud) {
			HUD.add(hud);
		}
	}

	public static List<Module> modules() {
		ensureInit();
		return Collections.unmodifiableList(MODULES);
	}

	public static List<HudModule> hudModules() {
		ensureInit();
		return Collections.unmodifiableList(HUD);
	}

	// ---------------------------------------------------------------- config

	public static void markDirty() {
		dirty = true;
	}

	private static void load() {
		byte[] data;
		try {
			data = EagRuntime.getStorage(STORAGE_KEY);
		} catch (RuntimeException e) {
			data = null;
		}
		if (data == null) {
			return;
		}
		try {
			JsonElement root = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) {
				return;
			}
			JsonObject o = root.getAsJsonObject();
			if (o.has("menuKey")) {
				menuKey.load(o.get("menuKey"));
			}
			JsonObject mods = o.has("modules") ? o.getAsJsonObject("modules") : new JsonObject();
			for (Module m : MODULES) {
				JsonElement e = mods.get(m.id);
				if (e != null && e.isJsonObject()) {
					m.load(e.getAsJsonObject());
				}
			}
		} catch (RuntimeException e) {
			// Corrupt config: keep defaults rather than breaking the game.
		}
		dirty = false;
	}

	public static void save() {
		if (!ready()) {
			return;
		}
		JsonObject o = new JsonObject();
		o.addProperty("version", 1);
		o.add("menuKey", menuKey.save());
		JsonObject mods = new JsonObject();
		for (Module m : MODULES) {
			mods.add(m.id, m.save());
		}
		o.add("modules", mods);
		try {
			EagRuntime.setStorage(STORAGE_KEY, o.toString().getBytes(StandardCharsets.UTF_8));
		} catch (RuntimeException ignored) {
		}
		dirty = false;
		lastSave = System.currentTimeMillis();
	}

	public static void resetAll() {
		if (!ready()) {
			return;
		}
		for (Module m : MODULES) {
			m.resetAll();
		}
		menuKey.reset();
		save();
	}

	// ---------------------------------------------------------------- hooks

	/** Hook: start of {@code Minecraft.tick()}. */
	public static void onTick() {
		if (!ready()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() != null) {
			releaseAllKeys();
		}
		for (Module m : MODULES) {
			if (m.isEnabled()) {
				try {
					m.tick();
				} catch (RuntimeException ignored) {
				}
			}
		}
		if (dirty && System.currentTimeMillis() - lastSave > 2000L) {
			save();
		}
	}

	/** Hook: end of {@code Hud.extractRenderState} (HUD not hidden). */
	public static void onRenderHud(GuiGraphicsExtractor g) {
		if (!ready()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof HudEditorScreen || mc.gui.hud.isHidden() || general.isEnabled() && general.hideHud()) {
			return;
		}
		g.nextStratum();
		for (Module m : MODULES) {
			if (m.isEnabled()) {
				try {
					m.renderOverlay(g);
				} catch (RuntimeException ignored) {
				}
			}
		}
		renderHudElements(g, false);
	}

	public static void renderHudElements(GuiGraphicsExtractor g, boolean editor) {
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		for (HudModule hud : HUD) {
			if (!hud.isEnabled() || (!editor && !hud.visible())) {
				continue;
			}
			renderOne(g, hud, sw, sh, editor);
		}
	}

	public static void renderOne(GuiGraphicsExtractor g, HudModule hud, int sw, int sh, boolean editor) {
		if (hud.absolute()) {
			try {
				hud.renderAbsolute(g, hud.screenX(sw), hud.screenY(sh), hud.scale(), editor);
			} catch (RuntimeException ignored) {
			}
			return;
		}
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		try {
			pose.translate(hud.screenX(sw), hud.screenY(sh));
			float s = hud.scale();
			pose.scale(s, s);
			hud.render(g, editor);
		} catch (RuntimeException ignored) {
		} finally {
			pose.popMatrix();
		}
	}

	/**
	 * Hook: start of {@code KeyboardHandler.keyPress}. Returns true when Dawn
	 * consumed the key and vanilla handling should be skipped.
	 */
	public static boolean onKey(int action, int key, Screen screen) {
		if (!ready()) {
			return false;
		}
		if (key >= 0 && key < HELD.length) {
			HELD[key] = action != 0 && screen == null;
		}
		if (screen != null) {
			return false;
		}
		if (action == 1 && menuKey.matches(key)) {
			openMenu();
			return true;
		}
		boolean consumed = false;
		for (Module m : MODULES) {
			if (m.isEnabled()) {
				try {
					consumed |= m.onKey(key, action);
				} catch (RuntimeException ignored) {
				}
			}
		}
		return consumed;
	}

	public static boolean isHeld(int key) {
		return key >= 0 && key < HELD.length && HELD[key];
	}

	private static void releaseAllKeys() {
		for (int i = 0; i < HELD.length; i++) {
			HELD[i] = false;
		}
	}

	public static void openMenu() {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.setScreen(new DawnMenuScreen(mc.gui.screen()));
	}

	/** Hook: {@code MouseHandler.onButton}. */
	public static void onMouseButton(int button, int action) {
		if (!ready()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (action == 1 && mc.gui.screen() == null) {
			cps.click(button);
		}
	}

	/** Hook: {@code MouseHandler.onScroll} in-game. True = consumed. */
	public static boolean onScroll(double amount) {
		if (!ready()) {
			return false;
		}
		return zoom.isEnabled() && zoom.onScroll(amount);
	}

	/** Hook: {@code Camera.calculateFov}. */
	public static float modifyFov(float fov) {
		if (!ready()) {
			return fov;
		}
		if (fovChanger.isEnabled()) {
			fov = fovChanger.fov(fov);
		}
		return zoom.isEnabled() ? fov * zoom.fovMultiplier() : fov;
	}

	/** Hook: {@code MouseHandler.turnPlayer}; scales mouse look while zoomed. */
	public static double sensitivityMultiplier() {
		if (!ready()) {
			return 1.0;
		}
		return zoom.isEnabled() ? zoom.sensitivityMultiplier() : 1.0;
	}

	/** Hook: {@code MouseHandler.turnPlayer}; true when freelook ate the turn. */
	public static boolean onTurn(double dx, double dy) {
		if (!ready()) {
			return false;
		}
		if (mousestrokes.isEnabled()) {
			mousestrokes.onMouse(dx, dy);
		}
		return perspective.isEnabled() && perspective.turn(dx, dy);
	}

	public static boolean isFreelooking() {
		return initialized && perspective.isEnabled() && perspective.active();
	}

	public static float freelookYaw() {
		return initialized ? perspective.yaw() : 0F;
	}

	public static float freelookPitch() {
		return initialized ? perspective.pitch() : 0F;
	}

	/** Hook: {@code Hud.extractCrosshair}; true = Dawn drew its own crosshair. */
	public static boolean onRenderCrosshair(GuiGraphicsExtractor g) {
		if (!ready()) {
			return false;
		}
		return crosshair.isEnabled() && crosshair.render(g);
	}

	/** Hook: lightmap brightness option. */
	public static float modifyBrightness(float gamma) {
		if (!ready()) {
			return gamma;
		}
		return brightness.isEnabled() ? brightness.gamma(gamma) : gamma;
	}

	/** Hook: lightmap night vision strength. */
	public static float modifyNightVision(float strength) {
		if (!ready()) {
			return strength;
		}
		return brightness.isEnabled() && brightness.nightVision() ? 1.0F : strength;
	}

	/** Hook: {@code ClientClockManager.getTotalTicks}. */
	public static long modifyClockTicks(Holder<WorldClock> definition, long totalTicks) {
		if (!ready()) {
			return totalTicks;
		}
		if (timeChanger.isEnabled() && definition.is(WorldClocks.OVERWORLD)) {
			long dayBase = Math.floorDiv(totalTicks, 24000L) * 24000L;
			return dayBase + Math.floorMod(timeChanger.time(), 24000L);
		}
		return totalTicks;
	}

	/** Hook: {@code Level.getRainLevel} on the client. */
	public static float modifyRain(float rain) {
		if (!ready()) {
			return rain;
		}
		return weatherChanger.isEnabled() ? weatherChanger.rain(rain) : rain;
	}

	/** Hook: {@code Level.getThunderLevel} on the client. */
	public static float modifyThunder(float thunder) {
		if (!ready()) {
			return thunder;
		}
		return weatherChanger.isEnabled() ? weatherChanger.thunder(thunder) : thunder;
	}

	/** Hook: {@code ToastManager.addToast}; false = drop the toast. */
	public static boolean allowToast(Toast toast) {
		if (!ready()) {
			return true;
		}
		return !toastControl.isEnabled() || toastControl.allow(toast);
	}

	/** Hook: {@code ParticleEngine.add}; false = drop the particle. */
	public static boolean allowParticle(Particle particle) {
		if (!ready()) {
			return true;
		}
		return !particles.isEnabled() || particles.allow(particle);
	}

	/** Hook: {@code FramerateLimitTracker.getFramerateLimit}. */
	public static int modifyFramerateLimit(int limit) {
		if (!ready()) {
			return limit;
		}
		return performance.isEnabled() ? performance.framerateLimit(limit) : limit;
	}

	// ---------------------------------------------------------------- batch 2 hooks

	/** Hook: {@code MultiPlayerGameMode.attack}. */
	public static void onAttack(Entity target) {
		if (!ready() || target == null) {
			return;
		}
		try {
			if (combo.isEnabled()) {
				combo.onAttack(target);
			}
			if (reach.isEnabled()) {
				reach.onAttack(target);
			}
			if (visuals.isEnabled()) {
				visuals.onAttack(target);
			}
		} catch (RuntimeException ignored) {
		}
	}

	/** Hook: totem entity event (35) in {@code ClientPacketListener}. */
	public static void onTotemPop(Entity entity) {
		if (ready() && totem.isEnabled()) {
			try {
				totem.onPop(entity);
			} catch (RuntimeException ignored) {
			}
		}
	}

	/** Hook: {@code ChatComponent.addMessage}; null drops the message. */
	public static Component onChatMessage(Component message) {
		if (!ready()) {
			return message;
		}
		try {
			if (hypixel.isEnabled()) {
				hypixel.onChat(message.getString());
			}
			if (chatOptions.isEnabled() && !chatOptions.allow(message)) {
				return null;
			}
			if (screenshot.isEnabled() && screenshot.drop(message)) {
				return null;
			}
			if (nickHider.isEnabled()) {
				message = nickHider.apply(message);
			}
			if (customChat.isEnabled()) {
				return customChat.apply(message);
			}
		} catch (RuntimeException ignored) {
		}
		return message;
	}

	/** Hook: chat history cap in {@code ChatComponent}. */
	public static int chatHistoryLimit(int vanilla) {
		return ready() && chatOptions.isEnabled() ? Math.max(vanilla, chatOptions.history.asInt()) : vanilla;
	}

	/** Hook: end of {@code FogRenderer.setupFog}. */
	public static void modifyFog(FogData fog, FogType type) {
		if (ready() && customFog.isEnabled()) {
			customFog.apply(fog, type);
		}
	}

	/** Hook: {@code Camera.tickFov} target modifier (sprint/speed FOV). */
	public static float modifyFovModifier(float modifier) {
		return ready() && fovChanger.isEnabled() ? fovChanger.modifier(modifier) : modifier;
	}

	/** Hook: {@code Camera.getMaxZoom} input distance. */
	public static float modifyCameraDistance(float distance) {
		return ready() && camera.isEnabled() ? camera.distance(distance) : distance;
	}

	public static boolean cameraNoClip() {
		return ready() && camera.isEnabled() && camera.noClip.on();
	}

	/** Hook: {@code GameRenderer.bobHurt}. */
	public static boolean noHurtCam() {
		return ready() && camera.isEnabled() && camera.noHurtCam.on();
	}

	/** Hook: {@code ItemInHandRenderer.submitArmWithItem}. */
	public static void applyViewModel(PoseStack pose, HumanoidArm arm) {
		if (ready() && viewModel.isEnabled()) {
			viewModel.apply(pose, arm);
		}
	}

	/** Hook: block outline colour in {@code LevelRenderer}. */
	public static int modifyBlockOutlineColor(int color) {
		return ready() && blockOverlay.isEnabled() ? blockOverlay.color.argb() : color;
	}

	/** Hook: block outline width in {@code LevelRenderer}. */
	public static float modifyBlockOutlineWidth(float width) {
		return ready() && blockOverlay.isEnabled() ? width * blockOverlay.width.asFloat() : width;
	}

	/** Hook: {@code LivingEntityRenderer.shouldShowName}; true forces the tag on. */
	public static boolean forceNametag(LivingEntity entity) {
		return ready() && nametags.isEnabled() && nametags.showOwn.on() && entity == Minecraft.getInstance().player;
	}

	/** Hook: {@code ItemEntityRenderer.extractRenderState}. */
	public static float itemEntityScale(ItemStack stack) {
		return ready() && uhcOverlay.isEnabled() ? uhcOverlay.scale(stack) : 1.0F;
	}

	public static boolean itemEntityHidden(ItemEntity item) {
		return ready() && itemDespawn.isEnabled() && itemDespawn.hidden(item);
	}

	public static boolean itemPhysicEnabled() {
		return ready() && itemPhysic.isEnabled();
	}

	public static void applyItemPhysic(PoseStack pose, float seed, AABB box, float minOffsetY) {
		itemPhysic.apply(pose, seed, box, minOffsetY);
	}

	/** Hook: {@code Screen.getTooltipFromItem}. */
	public static List<Component> modifyTooltip(ItemStack stack, List<Component> lines) {
		if (!ready() || stack.isEmpty()) {
			return lines;
		}
		if (!tooltips.isEnabled() && !saturation.isEnabled() && !shulkerTooltips.isEnabled()) {
			return lines;
		}
		List<Component> out = new java.util.ArrayList<>(lines);
		try {
			if (saturation.isEnabled()) {
				saturation.apply(stack, out);
			}
			if (shulkerTooltips.isEnabled()) {
				shulkerTooltips.apply(stack, out);
			}
			if (tooltips.isEnabled()) {
				tooltips.apply(stack, out);
			}
		} catch (RuntimeException ignored) {
		}
		return out;
	}

	public static boolean hideBossBar() {
		return ready() && bossBar.isEnabled();
	}

	public static boolean hideTitles() {
		return ready() && titleTweaker.isEnabled() && titleTweaker.hide.on();
	}

	public static float titleScale() {
		return ready() && titleTweaker.isEnabled() ? titleTweaker.scale.asFloat() : 1.0F;
	}

	public static boolean hideScoreboard() {
		return ready() && scoreboard.isEnabled() && scoreboard.hide.on();
	}

	public static boolean hideScoreNumbers() {
		return ready() && scoreboard.isEnabled() && scoreboard.hideNumbers.on();
	}

	public static float scoreboardScale() {
		return ready() && scoreboard.isEnabled() ? scoreboard.scale.asFloat() : 1.0F;
	}

	/** Hook: {@code PlayerTabOverlay.extractPingIcon}; true = Dawn drew it. */
	public static boolean renderTabPing(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, int latency) {
		return ready() && tablist.isEnabled() && tablist.renderPing(g, slotWidth, xo, yo, latency);
	}

	public static boolean hideTabHeader() {
		return ready() && tablist.isEnabled() && tablist.hideHeader.on();
	}

	public static boolean hideTabFooter() {
		return ready() && tablist.isEnabled() && tablist.hideFooter.on();
	}

	public static boolean hideInventoryEffects() {
		return ready() && inventory.isEnabled() && inventory.hideInventoryEffects.on();
	}

	public static boolean hideHudEffects() {
		return ready() && inventory.isEnabled() && inventory.hideHudEffects.on();
	}

	/** Hook: {@code LocalPlayer.drop}; false blocks the drop. */
	public static boolean allowDrop(ItemStack stack, boolean all) {
		return !ready() || !dropPrevention.isEnabled() || dropPrevention.allow(stack, all);
	}

	/** Hook: {@code AbstractMountInventoryScreen.extractRenderState}. */
	public static void renderMountScreen(GuiGraphicsExtractor g, LivingEntity mount, int left, int top, int imageWidth) {
		if (ready() && horses.isEnabled() && mount != null) {
			try {
				horses.render(g, mount, left, top, imageWidth);
			} catch (RuntimeException ignored) {
			}
		}
	}

	/** Hook: {@code DisconnectedScreen.init}; server for the Reconnect button. */
	public static ServerData reconnectTarget() {
		return ready() && reconnect.isEnabled() ? reconnect.target() : null;
	}

	public static void reconnect() {
		if (ready()) {
			reconnect.connect();
		}
	}

	// ---------------------------------------------------------------- batch 3 hooks

	/** Hook: {@code LevelExtractor}, inside the per-frame gizmo collection. */
	public static void emitWorldGizmos() {
		if (!ready()) {
			return;
		}
		try {
			if (teamTracker.isEnabled()) {
				teamTracker.emit();
			}
			if (lootBeams.isEnabled()) {
				lootBeams.emit();
			}
			if (lightLevel.isEnabled()) {
				lightLevel.emit();
			}
			if (mobOverlay.isEnabled()) {
				mobOverlay.emit();
			}
			if (waypoints.isEnabled()) {
				waypoints.emit();
			}
		} catch (RuntimeException ignored) {
		}
	}

	/** Hook: {@code GameRenderer}, after vanilla post effects. Fails closed if a shader is rejected. */
	public static void applyPostEffects(net.minecraft.client.renderer.ShaderManager shaders,
			com.mojang.blaze3d.pipeline.RenderTarget main, com.mojang.blaze3d.resource.GraphicsResourceAllocator pool) {
		if (!ready()) {
			return;
		}
		applyPost(shaders, main, pool, colorSaturation.isEnabled() ? colorSaturation.effect() : null);
		applyPost(shaders, main, pool, motionBlur.isEnabled() ? motionBlur.effect() : null);
	}

	private static void applyPost(net.minecraft.client.renderer.ShaderManager shaders, com.mojang.blaze3d.pipeline.RenderTarget main,
			com.mojang.blaze3d.resource.GraphicsResourceAllocator pool, net.minecraft.resources.Identifier id) {
		if (id == null) {
			return;
		}
		try {
			net.minecraft.client.renderer.PostChain chain = shaders.getOptionalPostChain(id, net.minecraft.client.renderer.LevelTargetBundle.MAIN_TARGETS);
			if (chain != null) {
				chain.process(main, pool);
			}
		} catch (RuntimeException ignored) {
		}
	}

	public static boolean hideHotbar() {
		return ready() && autohideHud.isEnabled() && autohideHud.hidden();
	}

	public static boolean hideArmorBar() {
		return ready() && armorBar.isEnabled() && armorBar.hideBar.on();
	}

	public static void renderArmorNumber(GuiGraphicsExtractor g, int armor, int xLeft, int y) {
		if (ready() && armorBar.isEnabled()) {
			armorBar.renderNumber(g, armor, xLeft, y);
		}
	}

	public static boolean singleHeartRow() {
		return ready() && hearts.isEnabled();
	}

	public static boolean hideOwnSkin(net.minecraft.client.player.AbstractClientPlayer player) {
		return ready() && nickHider.isEnabled() && nickHider.hidesSkin(player);
	}

	/** Hook: {@code PlayerTabOverlay.getNameForDisplay}. */
	public static Component modifyTabName(net.minecraft.client.multiplayer.PlayerInfo info, Component name) {
		if (!ready() || !nickHider.isEnabled()) {
			return name;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && info.getProfile().id().equals(mc.player.getUUID())) {
			return Component.literal(nickHider.nick.mode());
		}
		return name;
	}

	public static int subtitleBackground(int vanilla) {
		return ready() && subtitles.isEnabled() ? subtitles.background.argb() : vanilla;
	}

	public static int subtitleTextColor(int vanilla) {
		return ready() && subtitles.isEnabled() ? subtitles.textColor(vanilla) : vanilla;
	}

	/** Hook: {@code GuiGraphicsExtractor.itemDecorations}. */
	public static void renderItemDecoration(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, ItemStack stack, int x, int y) {
		if (ready() && potionHelp.isEnabled()) {
			try {
				potionHelp.decorate(g, font, stack, x, y);
			} catch (RuntimeException ignored) {
			}
		}
	}

	/** Hook: {@code Minecraft.resizeGui}. */
	public static int modifyGuiScale(com.mojang.blaze3d.platform.Window window, int vanilla) {
		if (!ready() || !uiScaling.isEnabled()) {
			return vanilla;
		}
		int max = window.calculateScale(0, false);
		return Math.max(1, Math.min(uiScaling.scale.asInt(), max));
	}

	/** Hook: {@code AdvancementWidget.extractHover}. */
	public static void renderAdvancementCriteria(GuiGraphicsExtractor g, net.minecraft.advancements.AdvancementProgress progress,
			int x, int y, int width, boolean above) {
		if (ready() && customAdvancements.isEnabled()) {
			try {
				customAdvancements.render(g, progress, x, y, width, above);
			} catch (RuntimeException ignored) {
			}
		}
	}

	public static float fireOffset() {
		return ready() && graphics.isEnabled() ? -graphics.fireHeight.asFloat() : 0.0F;
	}

	public static boolean noPumpkinOverlay() {
		return ready() && graphics.isEnabled() && graphics.noPumpkin.on();
	}

	public static boolean noVignette() {
		return ready() && graphics.isEnabled() && graphics.noVignette.on();
	}

	/** Hook: {@code ItemInHandRenderer.tick} swap scale. */
	public static float modifySwapScale(float scale) {
		return ready() && animations.isEnabled() && animations.noCooldownDip.on() ? 1.0F : scale;
	}

	public static boolean instantItemSwitch() {
		return ready() && animations.isEnabled() && animations.instantSwitch.on();
	}

	public static boolean noUseDip() {
		return ready() && animations.isEnabled() && animations.noUseDip.on();
	}

	/** Hook: {@code AbstractContainerScreen.extractContents}. */
	public static void darkenContainer(GuiGraphicsExtractor g, int w, int h) {
		if (ready() && darkMode.isEnabled()) {
			darkMode.darken(g, w, h);
		}
	}

	public static int containerLabelColor(int vanilla) {
		return ready() && darkMode.isEnabled() ? 0xFFE0E0E0 : vanilla;
	}

	public static int f3Background(int vanilla) {
		return ready() && customF3.isEnabled() && !customF3.background.on() ? 0 : vanilla;
	}

	public static int f3TextColor(int vanilla) {
		return ready() && customF3.isEnabled() ? customF3.textColor.argb() : vanilla;
	}

	public static boolean f3Shadow(boolean vanilla) {
		return ready() && customF3.isEnabled() ? customF3.shadow.on() : vanilla;
	}

	/** Dawn's own title/pause screens; on unless switched off in General. */
	public static boolean dawnMenusEnabled() {
		if (!ready()) {
			return false;
		}
		return !general.isEnabled() || general.dawnMenus.on();
	}
}

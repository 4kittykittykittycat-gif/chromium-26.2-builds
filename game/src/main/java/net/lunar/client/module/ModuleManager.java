package net.lunar.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.lunar.client.cosmetics.CapeModule;
import net.lunar.client.modules.CameraModules;
import net.lunar.client.modules.ChatWorldModules;
import net.lunar.client.modules.ItemDecorModules;
import net.lunar.client.modules.LegacyModules;
import net.lunar.client.modules.ShaderModules;
import net.lunar.client.modules.RenderModules;
import net.lunar.client.modules.hud.MapModules;
import net.lunar.client.modules.hud.KnockbackModules;
import net.lunar.client.modules.FreelookModule;
import net.lunar.client.modules.HudTweaks;
import net.lunar.client.modules.MiscModules;
import net.lunar.client.modules.hud.CooldownsModule;
import net.lunar.client.modules.hud.MoreHudModules;
import net.lunar.client.modules.VisualTweaks;
import net.lunar.client.modules.ZoomModule;
import net.lunar.client.modules.hud.DirectionHudModule;
import net.lunar.client.modules.hud.InfoHudModules;
import net.lunar.client.modules.hud.ItemCountModules;
import net.lunar.client.modules.hud.PotionEffectsModule;
import net.lunar.client.modules.hud.ArmorStatusModule;
import net.lunar.client.modules.hud.ClockModule;
import net.lunar.client.modules.hud.CoordinatesModule;
import net.lunar.client.modules.hud.CpsModule;
import net.lunar.client.modules.hud.FpsModule;
import net.lunar.client.modules.hud.KeystrokesModule;
import net.lunar.client.modules.hud.PingModule;
import net.lunar.client.modules.hud.ServerAddressModule;

/** Explicit registration list (no reflection/classpath scanning: TeaVM can't do it). */
public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private final List<HudModule> hudModules = new ArrayList<>();

	public final ZoomModule zoom;
	public final FreelookModule freelook;
	public final VisualTweaks.Fullbright fullbright;
	public final VisualTweaks.HurtCam hurtCam;
	public final VisualTweaks.WeatherChanger weather;
	public final CapeModule capes;
	public final CameraModules.Fov fov;
	public final CameraModules.DamageTint damageTint;
	public final HudTweaks.Crosshair crosshair;
	public final HudTweaks.OverlayMod overlayMod;
	public final HudTweaks.VanillaPart bossbar;
	public final HudTweaks.VanillaPart titles;
	public final HudTweaks.VanillaPart actionBar;
	public final HudTweaks.VanillaPart scoreboard;
	public final HudTweaks.ItemDropProtection dropProtection;
	public PotionEffectsModule potionEffects;
	public final MiscModules.HotbarKeyOverlay hotbarKeys;
	public final MiscModules.ParticleChanger particles;
	public final ChatWorldModules.Chat chat;
	public final ChatWorldModules.NickHider nickHider;
	public final ChatWorldModules.AutoTextActions autoTextActions;
	public final ChatWorldModules.Tab tab;
	public final ChatWorldModules.Nametag nametag;
	public final ChatWorldModules.BlockOutline blockOutline;
	public final ChatWorldModules.Fog fog;
	public final ChatWorldModules.CustomHeldItems heldItems;
	public final ChatWorldModules.HitColor hitColor;
	public final ChatWorldModules.MobSize mobSize;
	public final ChatWorldModules.InventorySearch inventorySearch;
	public final ChatWorldModules.SlotLocking slotLocking;
	public final HudTweaks.VanillaPart locatorBar;
	public final ItemDecorModules.TiersAsStackSize tiers;
	public final ItemDecorModules.PotionQuickDisplay potionQuick;
	public final ItemDecorModules.EnchantDecoration enchantText;
	public final ItemDecorModules.ShulkerPreview shulkerPreview;
	public final RenderModules.TntCountdown tntCountdown;
	public final RenderModules.PingNametag pingNametag;
	public final RenderModules.ItemPhysics itemPhysics;
	public final RenderModules.CustomDroppedItems droppedItems;
	public final RenderModules.TwoDItems twoDItems;
	public final RenderModules.SoundChanger soundChanger;
	public final RenderModules.HotbarCustomizer hotbar;
	public final RenderModules.InventoryMod inventoryMod;
	public final RenderModules.Shields shields;
	public final RenderModules.HeldItemAnimations heldAnimations;
	public final RenderModules.ContainerAnimations containerAnimations;
	public final RenderModules.F3Display f3;
	public final LegacyModules.OneSevenItemsLegacy oneSevenItemsLegacy;
	public final LegacyModules.OneSevenItemsModern oneSevenItemsModern;
	public final LegacyModules.OneSevenAnimationsLegacy oneSevenAnimLegacy;
	public final LegacyModules.OneSevenAnimationsModern oneSevenAnimModern;
	public final LegacyModules.OneSevenVisuals oneSevenVisuals;
	public final LegacyModules.ItemCustomizer itemCustomizer;
	public final LegacyModules.ShinyPots shinyPots;
	public final LegacyModules.UhcOverlay uhcOverlay;
	public final LegacyModules.Speclook speclook;
	public final LegacyModules.ServerCommandConfig serverCommands;
	public final LegacyModules.SlotBinding slotBinding;
	public final LegacyModules.ScrollableTooltips scrollTooltips;
	public final ShaderModules.TimeChanger timeChanger;
	public final ShaderModules.MotionBlur motionBlur;
	public final ShaderModules.ColorSaturation colorSaturation;

	public ModuleManager() {
		register(new FpsModule());
		register(new CpsModule());
		register(new PingModule());
		register(new ClockModule());
		register(new ServerAddressModule());
		register(new CoordinatesModule());
		register(new KeystrokesModule());
		register(new ArmorStatusModule());
		potionEffects = register(new PotionEffectsModule());
		register(new DirectionHudModule());
		register(new InfoHudModules.ToggleSneak());
		register(new InfoHudModules.Combo());
		register(new InfoHudModules.Reach());
		register(new InfoHudModules.Saturation());
		register(new InfoHudModules.Speed());
		register(new InfoHudModules.DayCounter());
		register(new InfoHudModules.Playtime());
		register(new InfoHudModules.Stopwatch());
		register(new ItemCountModules.Totems());
		register(new ItemCountModules.Arrows());
		register(new ItemCountModules.Potions());
		register(new MoreHudModules.ViewAngles());
		register(new MoreHudModules.PvpInfo());
		register(new MoreHudModules.Waila());
		register(new MoreHudModules.ItemTracker());
		register(new MoreHudModules.InventoryHud());
		register(new MoreHudModules.HeightLimit());
		register(new CameraModules.Snaplook());
		fov = register(new CameraModules.Fov());
		damageTint = register(new CameraModules.DamageTint());
		register(new CooldownsModule());
		crosshair = register(new HudTweaks.Crosshair());
		overlayMod = register(new HudTweaks.OverlayMod());
		bossbar = register(new HudTweaks.VanillaPart("BOSSBAR", "Bossbar", "Hide the boss health bar."));
		titles = register(new HudTweaks.VanillaPart("TITLES", "Titles", "Hide on-screen titles and subtitles."));
		actionBar = register(new HudTweaks.VanillaPart("ACTION_BAR", "Action Bar", "Hide action bar messages above the hotbar."));
		scoreboard = register(new HudTweaks.VanillaPart("SCOREBOARD", "Scoreboard", "Hide the sidebar scoreboard."));
		register(new HudTweaks.ChunkBorders());
		register(new HudTweaks.Hitbox());
		register(new HudTweaks.MenuBlur());
		dropProtection = register(new HudTweaks.ItemDropProtection());
		register(new MiscModules.Subtitles());
		register(new MiscModules.AttackIndicator());
		hotbarKeys = register(new MiscModules.HotbarKeyOverlay());
		register(new MiscModules.PackDisplay());
		register(new MiscModules.KillSounds());
		particles = register(new MiscModules.ParticleChanger());
		register(new MiscModules.PingHud());
		chat = register(new ChatWorldModules.Chat());
		nickHider = register(new ChatWorldModules.NickHider());
		autoTextActions = register(new ChatWorldModules.AutoTextActions());
		register(new ChatWorldModules.AutoTextHotkey());
		register(new ChatWorldModules.StickyNotes());
		tab = register(new ChatWorldModules.Tab());
		nametag = register(new ChatWorldModules.Nametag());
		blockOutline = register(new ChatWorldModules.BlockOutline());
		fog = register(new ChatWorldModules.Fog());
		heldItems = register(new ChatWorldModules.CustomHeldItems());
		hitColor = register(new ChatWorldModules.HitColor());
		mobSize = register(new ChatWorldModules.MobSize());
		inventorySearch = register(new ChatWorldModules.InventorySearch());
		slotLocking = register(new ChatWorldModules.SlotLocking());
		locatorBar = register(new HudTweaks.VanillaPart("LOCATOR_BAR", "Locator Bar", "Hide the player locator bar above the hotbar."));
		register(new KnockbackModules.KnockbackStats());
		register(new KnockbackModules.JumpTiming());
		register(new KnockbackModules.KnockbackTrainer());
		register(new KnockbackModules.GroundGraph());
		register(new KnockbackModules.HorseStats());
		tiers = register(new ItemDecorModules.TiersAsStackSize());
		potionQuick = register(new ItemDecorModules.PotionQuickDisplay());
		enchantText = register(new ItemDecorModules.EnchantDecoration());
		shulkerPreview = register(new ItemDecorModules.ShulkerPreview());
		tntCountdown = register(new RenderModules.TntCountdown());
		pingNametag = register(new RenderModules.PingNametag());
		itemPhysics = register(new RenderModules.ItemPhysics());
		droppedItems = register(new RenderModules.CustomDroppedItems());
		twoDItems = register(new RenderModules.TwoDItems());
		soundChanger = register(new RenderModules.SoundChanger());
		hotbar = register(new RenderModules.HotbarCustomizer());
		inventoryMod = register(new RenderModules.InventoryMod());
		shields = register(new RenderModules.Shields());
		heldAnimations = register(new RenderModules.HeldItemAnimations());
		containerAnimations = register(new RenderModules.ContainerAnimations());
		register(new RenderModules.GuiScale());
		f3 = register(new RenderModules.F3Display());
		register(new MapModules.Minimap());
		register(new MapModules.Waypoints());
		register(new MapModules.Markers());
		oneSevenItemsLegacy = register(new LegacyModules.OneSevenItemsLegacy());
		oneSevenItemsModern = register(new LegacyModules.OneSevenItemsModern());
		oneSevenAnimLegacy = register(new LegacyModules.OneSevenAnimationsLegacy());
		oneSevenAnimModern = register(new LegacyModules.OneSevenAnimationsModern());
		oneSevenVisuals = register(new LegacyModules.OneSevenVisuals());
		itemCustomizer = register(new LegacyModules.ItemCustomizer());
		shinyPots = register(new LegacyModules.ShinyPots());
		uhcOverlay = register(new LegacyModules.UhcOverlay());
		speclook = register(new LegacyModules.Speclook());
		serverCommands = register(new LegacyModules.ServerCommandConfig());
		slotBinding = register(new LegacyModules.SlotBinding());
		scrollTooltips = register(new LegacyModules.ScrollableTooltips());
		register(new LegacyModules.FpsDebug());
		register(new LegacyModules.LightOverlay());
		timeChanger = register(new ShaderModules.TimeChanger());
		motionBlur = register(new ShaderModules.MotionBlur());
		colorSaturation = register(new ShaderModules.ColorSaturation());
		register(new ShaderModules.GlintColorizer());
		zoom = register(new ZoomModule());
		freelook = register(new FreelookModule());
		fullbright = register(new VisualTweaks.Fullbright());
		hurtCam = register(new VisualTweaks.HurtCam());
		weather = register(new VisualTweaks.WeatherChanger());
		capes = register(new CapeModule());
	}

	private <T extends Module> T register(T module) {
		modules.add(module);
		if (module instanceof HudModule hud) {
			hudModules.add(hud);
		}
		return module;
	}

	public List<Module> all() {
		return Collections.unmodifiableList(modules);
	}

	public List<HudModule> hud() {
		return Collections.unmodifiableList(hudModules);
	}

	public Module byId(String id) {
		for (Module m : modules) {
			if (m.id().equals(id)) {
				return m;
			}
		}
		return null;
	}
}

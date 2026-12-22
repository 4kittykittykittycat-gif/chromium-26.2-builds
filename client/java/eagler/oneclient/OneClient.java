package eagler.oneclient;

import eagler.oneclient.config.OCConfig;
import eagler.oneclient.hud.HudModule;
import eagler.oneclient.mods.AutoText;
import eagler.oneclient.mods.BehindYou;
import eagler.oneclient.mods.Chatting;
import eagler.oneclient.mods.CoreModule;
import eagler.oneclient.mods.Crosshair;
import eagler.oneclient.mods.DamageTint;
import eagler.oneclient.mods.Freelook;
import eagler.oneclient.mods.Fullbright;
import eagler.oneclient.mods.NoHurtCam;
import eagler.oneclient.mods.TimeChanger;
import eagler.oneclient.mods.ToggleSprint;
import eagler.oneclient.mods.WeatherChanger;
import eagler.oneclient.mods.Zoom;
import eagler.oneclient.mods.hud.ArmorHud;
import eagler.oneclient.mods.hud.BiomeHud;
import eagler.oneclient.mods.hud.ClockHud;
import eagler.oneclient.mods.hud.CoordsHud;
import eagler.oneclient.mods.hud.CpsHud;
import eagler.oneclient.mods.hud.DayHud;
import eagler.oneclient.mods.hud.DirectionHud;
import eagler.oneclient.mods.hud.FpsHud;
import eagler.oneclient.mods.hud.KeystrokesHud;
import eagler.oneclient.mods.hud.PingHud;
import eagler.oneclient.mods.hud.PotionHud;
import eagler.oneclient.mods.hud.ServerHud;
import eagler.oneclient.mods.hud.SpeedHud;
import eagler.oneclient.mods.hud.SprintHud;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** OneClient for Eaglercraft 26.2: the module registry. Everything starts from {@link #init()}. */
public final class OneClient {
   public static final String NAME = "OneClient";
   public static final String VERSION = "1.0.0";
   public static final String PLATFORM = "Eaglercraft 26.2";

   private static final List<Module> MODULES = new ArrayList<>();
   private static final List<HudModule> HUDS = new ArrayList<>();
   private static boolean initialized;

   public static CoreModule core;
   public static ToggleSprint sprint;
   public static Crosshair crosshair;
   public static Zoom zoom;
   public static Freelook freelook;
   public static TimeChanger time;
   public static WeatherChanger weather;
   public static Fullbright fullbright;
   public static DamageTint damageTint;
   public static NoHurtCam noHurtCam;
   public static Chatting chatting;
   public static CpsHud cps;
   public static eagler.oneclient.mods.PolyNametag nametag;
   public static eagler.oneclient.mods.PolyHitbox hitbox;
   public static eagler.oneclient.mods.PolyBlur blur;
   public static eagler.oneclient.mods.OverflowParticles particles;
   public static eagler.oneclient.mods.OverflowAnimations animations;
   public static eagler.oneclient.mods.VanillaHud vanillaHud;
   public static eagler.oneclient.mods.ItemPhysic itemPhysic;
   public static eagler.oneclient.mods.WaveyCapes capes;
   public static eagler.oneclient.mods.MountOpacity mountOpacity;
   public static eagler.oneclient.mods.VignetteTweaks vignette;
   public static eagler.oneclient.mods.OverlayTweaks overlays;
   public static eagler.oneclient.mods.RenderTweaks renderTweaks;
   public static eagler.oneclient.mods.AppleSkin appleSkin;
   public static eagler.oneclient.mods.DetailArmorBar armorBar;
   public static eagler.oneclient.mods.BetterMountHud mountHud;
   public static eagler.oneclient.mods.ShulkerTooltip shulker;
   public static eagler.oneclient.mods.TooltipScroll tooltipScroll;
   public static eagler.oneclient.mods.SmoothScrolling smoothScroll;
   public static eagler.oneclient.mods.Controlling controlling;
   public static eagler.oneclient.mods.NoChatRestrictions noChatRestrictions;
   public static eagler.oneclient.mods.ChatBlock chatBlock;
   public static eagler.oneclient.mods.hud.ComboHud combo;
   public static FpsHud fpsHud;
   public static eagler.oneclient.mods.ConfirmDisconnect confirmDisconnect;
   public static eagler.oneclient.mods.ConfirmResetKeys confirmResetKeys;
   public static eagler.oneclient.mods.EffectTimer effectTimer;
   public static eagler.oneclient.mods.FovChanger fovChanger;
   public static eagler.oneclient.mods.BetterNightVision nightVision;
   public static eagler.oneclient.mods.BlockHighlight blockHighlight;
   public static eagler.oneclient.mods.NickHider nickHider;
   public static eagler.oneclient.mods.DroppedItemTweaks droppedItems;
   public static eagler.oneclient.mods.hud.ReachHud reach;

   private OneClient() {
   }

   public static boolean ready() {
      return initialized;
   }

   public static void init() {
      if (initialized) return;
      initialized = true;
      try {
         OCConfig.load();
         core = register(new CoreModule());
         // PvP / QoL / Visual / Utility: native versions of the OneClient bundle mods
         sprint = register(new ToggleSprint());
         crosshair = register(new Crosshair());
         zoom = register(new Zoom());
         freelook = register(new Freelook());
         register(new BehindYou());
         time = register(new TimeChanger());
         weather = register(new WeatherChanger());
         fullbright = register(new Fullbright());
         damageTint = register(new DamageTint());
         noHurtCam = register(new NoHurtCam());
         chatting = register(new Chatting());
         register(new AutoText());
         nametag = register(new eagler.oneclient.mods.PolyNametag());
         hitbox = register(new eagler.oneclient.mods.PolyHitbox());
         blur = register(new eagler.oneclient.mods.PolyBlur());
         particles = register(new eagler.oneclient.mods.OverflowParticles());
         animations = register(new eagler.oneclient.mods.OverflowAnimations());
         vanillaHud = register(new eagler.oneclient.mods.VanillaHud());
         itemPhysic = register(new eagler.oneclient.mods.ItemPhysic());
         capes = register(new eagler.oneclient.mods.WaveyCapes());
         mountOpacity = register(new eagler.oneclient.mods.MountOpacity());
         vignette = register(new eagler.oneclient.mods.VignetteTweaks());
         overlays = register(new eagler.oneclient.mods.OverlayTweaks());
         renderTweaks = register(new eagler.oneclient.mods.RenderTweaks());
         appleSkin = register(new eagler.oneclient.mods.AppleSkin());
         armorBar = register(new eagler.oneclient.mods.DetailArmorBar());
         mountHud = register(new eagler.oneclient.mods.BetterMountHud());
         shulker = register(new eagler.oneclient.mods.ShulkerTooltip());
         tooltipScroll = register(new eagler.oneclient.mods.TooltipScroll());
         smoothScroll = register(new eagler.oneclient.mods.SmoothScrolling());
         controlling = register(new eagler.oneclient.mods.Controlling());
         noChatRestrictions = register(new eagler.oneclient.mods.NoChatRestrictions());
         chatBlock = register(new eagler.oneclient.mods.ChatBlock());
         register(new eagler.oneclient.mods.hud.JadeHud());
         combo = register(new eagler.oneclient.mods.hud.ComboHud());
         reach = register(new eagler.oneclient.mods.hud.ReachHud());
         register(new eagler.oneclient.mods.hud.RotationHud());
         register(new eagler.oneclient.mods.hud.LightHud());
         register(new eagler.oneclient.mods.hud.GameTimeHud());
         register(new eagler.oneclient.mods.hud.PlayTimeHud());
         register(new eagler.oneclient.mods.hud.SaturationHud());
         register(new eagler.oneclient.mods.hud.EntitiesHud());
         register(new eagler.oneclient.mods.hud.BlockAboveHud());
         register(new eagler.oneclient.mods.hud.MemoryHud());
         confirmDisconnect = register(new eagler.oneclient.mods.ConfirmDisconnect());
         confirmResetKeys = register(new eagler.oneclient.mods.ConfirmResetKeys());
         effectTimer = register(new eagler.oneclient.mods.EffectTimer());
         fovChanger = register(new eagler.oneclient.mods.FovChanger());
         final eagler.oneclient.mods.NumericalEnchantments ne = register(new eagler.oneclient.mods.NumericalEnchantments());
         SharedHooks.numericEnchantments = ne::on;
         nightVision = register(new eagler.oneclient.mods.BetterNightVision());
         blockHighlight = register(new eagler.oneclient.mods.BlockHighlight());
         nickHider = register(new eagler.oneclient.mods.NickHider());
         droppedItems = register(new eagler.oneclient.mods.DroppedItemTweaks());
         register(new eagler.oneclient.mods.AutoTip());
         final eagler.oneclient.mods.ShulkerTooltip sh = shulker;
         SharedHooks.tooltipImage = sh::image;
         // HUD elements (EvergreenHUD / VanillaHUD set)
         fpsHud = register(new FpsHud());
         cps = register(new CpsHud());
         register(new CoordsHud());
         register(new DirectionHud());
         register(new PingHud());
         register(new ClockHud());
         register(new SpeedHud());
         register(new ServerHud());
         register(new DayHud());
         register(new BiomeHud());
         register(new SprintHud());
         register(new ArmorHud());
         register(new PotionHud());
         register(new KeystrokesHud());
         for (Module m : MODULES) m.load();
         for (Module m : MODULES) {
            if (m.on()) m.onEnableSilently();
         }
         System.out.println("[OneClient] " + VERSION + " ready with " + MODULES.size() + " mods");
      } catch (Throwable t) {
         System.err.println("[OneClient] init failed: " + t);
         t.printStackTrace();
      }
   }

   private static <T extends Module> T register(final T module) {
      MODULES.add(module);
      if (module instanceof HudModule) HUDS.add((HudModule)module);
      return module;
   }

   /** Switch config profile and re-apply every module. */
   public static void switchProfile(final String profile) {
      eagler.oneclient.config.OCConfig.switchTo(profile);
      for (Module m : MODULES) m.reload();
   }

   /** Re-read the active profile into every module (after a profile was renamed or reset). */
   public static void reloadAll() {
      for (Module m : MODULES) m.reload();
   }

   public static List<Module> modules() {
      return Collections.unmodifiableList(MODULES);
   }

   public static List<HudModule> huds() {
      return Collections.unmodifiableList(HUDS);
   }
}

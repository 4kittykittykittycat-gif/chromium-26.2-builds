package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import eagler.oneclient.gui.HudEditorScreen;
import eagler.oneclient.gui.ModsScreen;
import eagler.oneclient.gui.Theme;
import net.minecraft.client.Minecraft;

/** OneClient itself: main menu, theme, and the keys that open the OneClient menus. */
public final class CoreModule extends Module {
   public final Setting.Bool vanillaMenu;
   public final Setting.Choice theme;
   public final Setting.Bool customAccent;
   public final Setting.Color accentColor;
   public final Setting.Bool animations;
   public final Setting.Bool menuSounds;
   public final Setting.Bool pauseButton;
   public final Setting.Key menuKey;
   public final Setting.Key hudKey;
   public final Setting.Bool setupDone;

   public CoreModule() {
      super("oneclient", "OneClient", "Main menu, theme and OneClient keys.", Category.UTILITY, "OneClient", true);
      this.vanillaMenu = this.add(new Setting.Bool("vanilla_menu", "Vanilla Main Menu", "Use the vanilla Minecraft title screen instead of the OneClient main menu.", false)).in("General");
      this.pauseButton = this.add(new Setting.Bool("pause_button", "Pause Menu Button", "Show the OneClient button on the pause menu.", true)).in("General");
      this.menuSounds = this.add(new Setting.Bool("menu_sounds", "Menu Click Sounds", "Play the button sound in OneClient menus.", true)).in("General");
      this.theme = this.add(new Setting.Choice("theme", "Theme", "Colours of the OneClient menus.", 0, Theme.names())).in("Appearance");
      this.customAccent = this.add(new Setting.Bool("custom_accent", "Custom Accent", "Use your own accent colour instead of the theme's.", false)).in("Appearance");
      this.accentColor = this.add(new Setting.Color("accent", "Accent Color", "", 0xFF405DFF)).in("Appearance");
      this.animations = this.add(new Setting.Bool("animations", "Animations", "Animate menus, switches and hover effects.", true)).in("Appearance");
      this.menuKey = this.add(new Setting.Key("menu_key", "Open Mods Menu", "Opens the OneClient mods menu in game.", 344)).in("Keybinds");
      this.hudKey = this.add(new Setting.Key("hud_key", "Edit HUD", "Opens the HUD editor in game.", -1)).in("Keybinds");
      this.setupDone = this.add(new Setting.Bool("setup_done", "Setup Done", "", false)).hide();
   }

   @Override
   public boolean canDisable() {
      return false;
   }

   @Override
   public boolean onKey(final Minecraft mc, final int key, final boolean pressed) {
      if (!pressed || key < 0) return false;
      if (key == this.menuKey.get()) {
         mc.gui.setScreen(new ModsScreen(null));
         return true;
      }
      if (key == this.hudKey.get()) {
         mc.gui.setScreen(new HudEditorScreen(null));
         return true;
      }
      return false;
   }
}

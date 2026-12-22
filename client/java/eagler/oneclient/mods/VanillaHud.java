package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** VanillaHUD: tweaks for the vanilla HUD (scoreboard, titles, action bar, boss bar). */
public final class VanillaHud extends Module {
   public final Setting.Bool hideScoreNumbers;
   public final Setting.Slider titleScale;
   public final Setting.Bool hideActionBar;
   public final Setting.Bool hideBossBar;
   public final Setting.Bool hideScoreboard;

   public VanillaHud() {
      super("vanillahud", "VanillaHUD", "Customise the vanilla HUD.", Category.HUD, "VanillaHUD", false);
      this.hideScoreNumbers = this.add(new Setting.Bool("score_numbers", "Hide Scoreboard Numbers", "Remove the red numbers on the sidebar.", true)).in("Scoreboard");
      this.hideScoreboard = this.add(new Setting.Bool("scoreboard", "Hide Scoreboard", "", false)).in("Scoreboard");
      this.titleScale = this.add(new Setting.Slider("title_scale", "Title Scale", "", 0.25, 2, 0.05, 1, "x")).in("Titles");
      this.hideActionBar = this.add(new Setting.Bool("action_bar", "Hide Action Bar", "", false)).in("Titles");
      this.hideBossBar = this.add(new Setting.Bool("boss_bar", "Hide Boss Bar", "", false)).in("Titles");
   }
}

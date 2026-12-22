package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** PolyNametag: your own nametag in third person, text shadow and background control. */
public final class PolyNametag extends Module {
   public final Setting.Bool showOwn;
   public final Setting.Bool shadow;
   public final Setting.Bool background;
   public final Setting.Slider opacity;
   public final Setting.Color bgColor;

   public PolyNametag() {
      super("polynametag", "PolyNametag", "Nametag tweaks: show your own, shadow, background.", Category.VISUAL, "PolyNametag", false);
      this.showOwn = this.add(new Setting.Bool("show_own", "Show Own Nametag", "See your name above your head in third person.", true));
      this.shadow = this.add(new Setting.Bool("shadow", "Text Shadow", "", false));
      this.background = this.add(new Setting.Bool("background", "Background", "", true));
      this.opacity = this.add(new Setting.Slider("opacity", "Background Opacity", "", 0, 100, 1, 25, "%"));
      this.bgColor = this.add(new Setting.Color("bg_color", "Background Color", "", 0xFF000000));
   }

   public int background(final int vanilla) {
      if (!this.background.get()) return 0;
      int a = (int)Math.round(this.opacity.get() * 2.55);
      return a << 24 | this.bgColor.get() & 0xFFFFFF;
   }
}

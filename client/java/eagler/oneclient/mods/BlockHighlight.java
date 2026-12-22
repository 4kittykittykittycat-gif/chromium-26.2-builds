package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;

/** Block Highlight: colour and thickness of the targeted-block outline. */
public final class BlockHighlight extends Module {
   public final Setting.Color color;
   public final Setting.Slider width;
   public final Setting.Bool chroma;

   public BlockHighlight() {
      super("blockhighlight", "Block Highlight", "Customise the outline of the block you're looking at.", Category.VISUAL, "Block Highlight", false);
      this.color = this.add(new Setting.Color("color", "Outline Color", "", 0x66000000));
      this.width = this.add(new Setting.Slider("width", "Outline Width", "", 0.5, 5, 0.1, 1, "x"));
      this.chroma = this.add(new Setting.Bool("chroma", "Chroma", "Cycle through colours.", false));
   }

   public int color() {
      if (!this.chroma.get()) return this.color.get();
      float h = (System.currentTimeMillis() % 4000L) / 4000.0F;
      int rgb = net.minecraft.util.Mth.hsvToRgb(h, 0.8F, 1.0F) & 0xFFFFFF;
      return (this.color.get() & 0xFF000000) | rgb;
   }
}

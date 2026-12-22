package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** AppleSkin: saturation on the hunger bar and a preview of what held food restores. */
public final class AppleSkin extends Module {
   private static final Identifier SAT = Identifier.withDefaultNamespace("textures/oneclient/appleskin.png");
   private static final Identifier FULL = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier HALF = Identifier.withDefaultNamespace("hud/food_half");
   public final Setting.Bool saturation;
   public final Setting.Bool preview;

   public AppleSkin() {
      super("appleskin", "AppleSkin", "Saturation and food value previews on the hunger bar.", Category.HUD, "AppleSkin", true);
      this.saturation = this.add(new Setting.Bool("saturation", "Show Saturation", "Gold outlines over the hunger bar.", true));
      this.preview = this.add(new Setting.Bool("preview", "Preview Held Food", "Flash what the food in your hand would restore.", true));
   }

   public void render(final GuiGraphicsExtractor g, final Player player, final int y, final int xRight) {
      int food = player.getFoodData().getFoodLevel();
      if (this.preview.get()) {
         ItemStack held = player.getMainHandItem();
         FoodProperties fp = held.get(DataComponents.FOOD);
         if (fp == null) {
            held = player.getOffhandItem();
            fp = held.get(DataComponents.FOOD);
         }
         if (fp != null) {
            int after = Math.min(20, food + fp.nutrition());
            float a = (float)(Math.sin(System.currentTimeMillis() / 180.0) * 0.25 + 0.5);
            int col = (int)(a * 255) << 24 | 0xFFFFFF;
            for (int i = food / 2; i < 10; i++) {
               int x = xRight - i * 8 - 9;
               if (i * 2 + 1 < after) g.blitSprite(RenderPipelines.GUI_TEXTURED, FULL, x, y, 9, 9, col);
               else if (i * 2 + 1 == after) g.blitSprite(RenderPipelines.GUI_TEXTURED, HALF, x, y, 9, 9, col);
            }
         }
      }
      if (this.saturation.get()) {
         float sat = player.getFoodData().getSaturationLevel();
         int s = (int)Math.ceil(sat);
         for (int i = 0; i < 10 && i * 2 < s; i++) {
            int x = xRight - i * 8 - 9;
            int u = i * 2 + 1 < s ? 0 : 9;
            g.blit(RenderPipelines.GUI_TEXTURED, SAT, x, y, (float)u, 0.0F, 9, 9, 18, 9);
         }
      }
   }
}

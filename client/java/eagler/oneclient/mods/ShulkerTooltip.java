package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** ShulkerBoxTooltip: shows a shulker box's contents as a grid in its tooltip. */
public final class ShulkerTooltip extends Module {
   public final Setting.Bool colored;

   public ShulkerTooltip() {
      super("shulkerboxtooltip", "ShulkerBoxTooltip", "Preview shulker box contents in the tooltip.", Category.QOL, "ShulkerBoxTooltip", true);
      this.colored = this.add(new Setting.Bool("colored", "Tint By Box Color", "", true));
   }

   public Optional<TooltipComponent> image(final ItemStack stack) {
      if (!this.on() || !(stack.getItem() instanceof BlockItem) || !(((BlockItem)stack.getItem()).getBlock() instanceof ShulkerBoxBlock)) return null;
      ItemContainerContents c = stack.get(DataComponents.CONTAINER);
      if (c == null) return null;
      NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
      c.copyInto(items);
      boolean any = false;
      for (ItemStack s : items) any |= !s.isEmpty();
      if (!any) return null;
      int tint = 0xFFFFFFFF;
      if (this.colored.get()) {
         net.minecraft.world.item.DyeColor color = ((ShulkerBoxBlock)((BlockItem)stack.getItem()).getBlock()).getColor();
         if (color != null) tint = 0xFF000000 | color.getTextureDiffuseColor();
      }
      return Optional.of(new Data(items, tint));
   }

   public record Data(NonNullList<ItemStack> items, int tint) implements TooltipComponent {
   }

   public static final class Client implements ClientTooltipComponent {
      private final Data data;

      public Client(final Data data) {
         this.data = data;
      }

      @Override
      public int getHeight(final Font font) {
         return 3 * 18 + 6;
      }

      @Override
      public int getWidth(final Font font) {
         return 9 * 18 + 2;
      }

      @Override
      public void extractImage(final Font font, final int x, final int y, final int w, final int h, final GuiGraphicsExtractor g) {
         int bg = (this.data.tint() & 0xFFFFFF) == 0xFFFFFF ? 0x55000000 : 0x66000000 | this.data.tint() & 0xFFFFFF;
         g.fill(x, y + 2, x + 9 * 18 + 2, y + 2 + 3 * 18 + 2, bg);
         for (int i = 0; i < 27; i++) {
            int sx = x + 1 + (i % 9) * 18;
            int sy = y + 3 + (i / 9) * 18;
            g.fill(sx, sy, sx + 17, sy + 17, 0x40000000);
            ItemStack s = this.data.items().get(i);
            if (!s.isEmpty()) {
               g.item(s, sx, sy);
               g.itemDecorations(font, s, sx, sy);
            }
         }
      }
   }
}

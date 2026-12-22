package eagler.oneclient;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Hooks called from shared (client + server worker) code. No client classes here. */
public final class SharedHooks {
   public static volatile Function<ItemStack, Optional<TooltipComponent>> tooltipImage;
   public static volatile java.util.function.BooleanSupplier numericEnchantments;

   private SharedHooks() {
   }

   public static Optional<TooltipComponent> tooltipImage(final ItemStack stack) {
      Function<ItemStack, Optional<TooltipComponent>> f = tooltipImage;
      return f == null ? null : f.apply(stack);
   }

   public static net.minecraft.network.chat.Component enchantLevel(final int level) {
      java.util.function.BooleanSupplier f = numericEnchantments;
      if (f != null && f.getAsBoolean()) return net.minecraft.network.chat.Component.literal(String.valueOf(level));
      return net.minecraft.network.chat.Component.translatable("enchantment.level." + level);
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Detail Armor Bar: armor icons coloured by each piece's material, dimmed when damaged. */
public final class DetailArmorBar extends Module {
   private static final Identifier FULL = Identifier.withDefaultNamespace("hud/armor_full");
   private static final Identifier HALF = Identifier.withDefaultNamespace("hud/armor_half");
   private static final EquipmentSlot[] ORDER = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
   private static final String[] MATERIALS = {"leather", "chainmail", "copper", "iron", "golden", "diamond", "netherite", "turtle"};
   private static final int[] COLORS = {0xFFA0673F, 0xFFB9B9B9, 0xFFE07C4F, 0xFFF0F0F0, 0xFFFFDE45, 0xFF4BE3DA, 0xFF5A4A4F, 0xFF47BF4A};
   // defense points per material: head, chest, legs, feet
   private static final int[][] POINTS = {{1, 3, 2, 1}, {2, 5, 4, 1}, {2, 4, 3, 1}, {2, 6, 5, 2}, {2, 5, 3, 1}, {3, 8, 6, 3}, {3, 8, 6, 3}, {2, 0, 0, 0}};
   public final Setting.Bool durabilityFade;

   public DetailArmorBar() {
      super("detailarmorbar", "Detail Armor Bar", "Armor bar coloured by material.", Category.HUD, "DetailArmorBar Reconstructed", true);
      this.durabilityFade = this.add(new Setting.Bool("durability", "Fade With Durability", "Damaged pieces look dimmer.", true));
   }

   private static int material(final ItemStack s) {
      String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
      for (int i = 0; i < MATERIALS.length; i++) if (p.startsWith(MATERIALS[i])) return i;
      return -1;
   }

   private static int slotIndex(final EquipmentSlot s) {
      return s == EquipmentSlot.HEAD ? 0 : s == EquipmentSlot.CHEST ? 1 : s == EquipmentSlot.LEGS ? 2 : 3;
   }

   public void render(final GuiGraphicsExtractor g, final Player player, final int y, final int xLeft) {
      int pos = 0;
      for (EquipmentSlot slot : ORDER) {
         ItemStack s = player.getItemBySlot(slot);
         if (s.isEmpty()) continue;
         int m = material(s);
         int pts = m < 0 ? 0 : POINTS[m][slotIndex(slot)];
         if (pts <= 0) continue;
         int col = m < 0 ? 0xFFFFFFFF : COLORS[m];
         if (this.durabilityFade.get() && s.isDamageableItem() && s.getMaxDamage() > 0) {
            float f = 1.0F - (float)s.getDamageValue() / s.getMaxDamage();
            int a = (int)(255 * (0.45F + 0.55F * f));
            col = a << 24 | col & 0xFFFFFF;
         }
         for (int p = 0; p < pts && pos < 20; p++, pos++) {
            int icon = pos / 2;
            boolean half = pos % 2 == 0 && p == pts - 1;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, half ? HALF : FULL, xLeft + icon * 8, y, 9, 9, col);
         }
      }
   }
}

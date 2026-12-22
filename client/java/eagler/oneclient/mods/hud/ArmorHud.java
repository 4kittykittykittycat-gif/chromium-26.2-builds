package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armor and held-item durability (ukus-armor-hud / DetailArmorBar style). */
public final class ArmorHud extends HudModule {
   private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public final Setting.Bool showHeld;
   public final Setting.Choice durability;
   private final List<ItemStack> items = new ArrayList<>();

   public ArmorHud() {
      super("hud_armor", "Armor Status", "Your armor and its durability.", "ukus-armor-hud", true, 0.995, 0.75);
      this.showHeld = this.add(new Setting.Bool("held", "Show Held Item", "", true));
      this.durability = this.add(new Setting.Choice("durability", "Durability", "", 0, "Remaining", "Percent", "Remaining / Max", "Hidden"));
      this.background.defaultTo(false);
   }

   private void collect(final Minecraft mc, final boolean preview) {
      this.items.clear();
      if (mc.player != null) {
         for (EquipmentSlot slot : SLOTS) {
            ItemStack s = mc.player.getItemBySlot(slot);
            if (!s.isEmpty()) this.items.add(s);
         }
         if (this.showHeld.get()) {
            ItemStack held = mc.player.getMainHandItem();
            if (!held.isEmpty()) this.items.add(held);
         }
      }
      if (this.items.isEmpty() && preview) {
         this.items.add(new ItemStack(Items.DIAMOND_HELMET));
         this.items.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
         this.items.add(new ItemStack(Items.DIAMOND_LEGGINGS));
         this.items.add(new ItemStack(Items.DIAMOND_BOOTS));
         this.items.add(new ItemStack(Items.DIAMOND_SWORD));
      }
   }

   @Override
   public boolean shouldRender(final Minecraft mc) {
      if (mc.player == null) return false;
      for (EquipmentSlot slot : SLOTS) if (!mc.player.getItemBySlot(slot).isEmpty()) return true;
      return this.showHeld.get() && !mc.player.getMainHandItem().isEmpty();
   }

   private String label(final ItemStack s) {
      if (!s.isDamageableItem()) return s.getCount() > 1 ? Integer.toString(s.getCount()) : "";
      int max = s.getMaxDamage();
      int left = max - s.getDamageValue();
      switch (this.durability.get()) {
         case 1:
            return (max <= 0 ? 100 : left * 100 / max) + "%";
         case 2:
            return left + "/" + max;
         case 3:
            return "";
         default:
            return Integer.toString(left);
      }
   }

   private int labelColor(final ItemStack s) {
      if (!s.isDamageableItem()) return this.textColor.get();
      float f = 1.0F - (float)s.getDamageValue() / Math.max(1, s.getMaxDamage());
      if (f > 0.6F) return this.textColor.get();
      if (f > 0.3F) return 0xFFFFD040;
      return 0xFFFF5050;
   }

   @Override
   public int draw(final GuiGraphicsExtractor g, final Minecraft mc, final boolean preview) {
      this.collect(mc, preview);
      int textW = 0;
      for (ItemStack s : this.items) textW = Math.max(textW, mc.font.width(this.label(s)));
      int w = 16 + (textW > 0 ? 3 + textW : 0) + 4;
      int h = Math.max(16, this.items.size() * 17) + 4;
      this.box(g, w, h);
      int y = 2;
      for (ItemStack s : this.items) {
         g.item(s, 2, y);
         String l = this.label(s);
         if (!l.isEmpty()) g.text(mc.font, l, 21, y + 4, this.labelColor(s), this.shadow.get());
         y += 17;
      }
      return size(w, h);
   }
}

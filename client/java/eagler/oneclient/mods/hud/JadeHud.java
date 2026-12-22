package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Jade: what you're looking at, with its icon and health. */
public final class JadeHud extends HudModule {
   public final Setting.Bool showHealth;

   public JadeHud() {
      super("jade", "Jade", "Shows the block or mob you're looking at.", "Jade", true, 0.5, 0.01);
      this.showHealth = this.add(new Setting.Bool("health", "Show Health", "", true));
   }

   private String name;
   private ItemStack icon = ItemStack.EMPTY;
   private String extra;

   private boolean resolve(final Minecraft mc, final boolean preview) {
      this.name = null;
      this.extra = null;
      this.icon = ItemStack.EMPTY;
      Entity e = mc.crosshairPickEntity;
      if (e != null) {
         this.name = e.getDisplayName().getString();
         if (e instanceof LivingEntity && this.showHealth.get()) {
            LivingEntity l = (LivingEntity)e;
            this.extra = "❤ " + Math.round(l.getHealth() * 10) / 10.0 + " / " + Math.round(l.getMaxHealth());
         }
         return true;
      }
      HitResult hr = mc.hitResult;
      if (mc.level != null && hr instanceof BlockHitResult && hr.getType() == HitResult.Type.BLOCK) {
         BlockPos pos = ((BlockHitResult)hr).getBlockPos();
         BlockState st = mc.level.getBlockState(pos);
         if (!st.isAir()) {
            this.name = st.getBlock().getName().getString();
            this.icon = new ItemStack(st.getBlock().asItem());
            return true;
         }
      }
      if (preview) {
         this.name = "Grass Block";
         this.icon = new ItemStack(Items.GRASS_BLOCK);
         return true;
      }
      return false;
   }

   @Override
   public boolean shouldRender(final Minecraft mc) {
      return mc.player != null && (mc.crosshairPickEntity != null || mc.hitResult instanceof BlockHitResult && mc.hitResult.getType() == HitResult.Type.BLOCK);
   }

   @Override
   public int draw(final GuiGraphicsExtractor g, final Minecraft mc, final boolean preview) {
      if (!this.resolve(mc, preview)) return size(60, 20);
      boolean hasIcon = !this.icon.isEmpty();
      int tx = hasIcon ? 24 : 6;
      int w = tx + Math.max(mc.font.width(this.name), this.extra == null ? 0 : mc.font.width(this.extra)) + 6;
      int h = this.extra == null ? 20 : 28;
      this.box(g, w, h);
      if (hasIcon) g.item(this.icon, 4, (h - 16) / 2);
      g.text(mc.font, this.name, tx, this.extra == null ? 6 : 5, this.textColor.get(), this.shadow.get());
      if (this.extra != null) g.text(mc.font, this.extra, tx, 16, 0xFFFF6B6B, this.shadow.get());
      return size(w, h);
   }
}

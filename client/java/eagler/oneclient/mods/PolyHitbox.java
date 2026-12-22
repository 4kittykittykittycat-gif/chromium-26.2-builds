package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** PolyHitbox: always-on, colourable hitboxes with per-type filters. */
public final class PolyHitbox extends Module {
   public final Setting.Color color;
   public final Setting.Color hoverColor;
   public final Setting.Bool players;
   public final Setting.Bool mobs;
   public final Setting.Bool items;
   public final Setting.Bool projectiles;
   public final Setting.Bool others;
   public final Setting.Bool eyeLine;
   public final Setting.Bool lookVector;
   public final Setting.Key key;

   public PolyHitbox() {
      super("polyhitbox", "PolyHitbox", "Customisable entity hitboxes.", Category.PVP, "PolyHitbox", false);
      this.color = this.add(new Setting.Color("color", "Hitbox Color", "", 0xFFFFFFFF));
      this.hoverColor = this.add(new Setting.Color("hover_color", "Targeted Color", "Colour of the entity you're aiming at.", 0xFFFF5555));
      this.players = this.add(new Setting.Bool("players", "Players", "", true)).in("Show For");
      this.mobs = this.add(new Setting.Bool("mobs", "Mobs", "", true)).in("Show For");
      this.items = this.add(new Setting.Bool("items", "Items", "", false)).in("Show For");
      this.projectiles = this.add(new Setting.Bool("projectiles", "Projectiles", "", true)).in("Show For");
      this.others = this.add(new Setting.Bool("others", "Other Entities", "", false)).in("Show For");
      this.eyeLine = this.add(new Setting.Bool("eye", "Eye Height Line", "", true)).in("Details");
      this.lookVector = this.add(new Setting.Bool("look", "Look Direction", "", true)).in("Details");
      this.key = this.add(new Setting.Key("key", "Toggle Key", "", -1)).in("Details");
      this.enabled.onChange(s -> refresh());
   }

   private static void refresh() {
      try {
         Minecraft.getInstance().levelExtractor.debugRenderer.refreshRendererList();
      } catch (Throwable ignored) {
      }
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (k < 0 || k != this.key.get()) return false;
      if (pressed) this.enabled.toggle();
      return true;
   }

   public boolean show(final Entity e) {
      if (!this.on()) return true;
      if (e instanceof Player) return this.players.get();
      if (e instanceof LivingEntity) return this.mobs.get();
      if (e instanceof ItemEntity) return this.items.get();
      if (e instanceof Projectile) return this.projectiles.get();
      return this.others.get();
   }

   public int color(final Entity e, final int vanilla) {
      if (!this.on()) return vanilla;
      return e == Minecraft.getInstance().crosshairPickEntity ? this.hoverColor.get() : this.color.get();
   }
}

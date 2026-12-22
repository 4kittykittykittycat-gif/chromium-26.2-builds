package eagler.oneclient.mods.hud;

import eagler.oneclient.hud.TextHud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Distance to the last entity you hit. */
public final class ReachHud extends TextHud {
   private double reach = -1;
   private long last;

   public ReachHud() {
      super("hud_reach", "Reach", "Distance of your last hit.", "EvergreenHUD", false, 0.3, 0.01, 100);
   }

   public void hit(final Player p, final Entity target) {
      Vec3 eye = p.getEyePosition();
      AABB b = target.getBoundingBox();
      double cx = Math.max(b.minX, Math.min(eye.x, b.maxX));
      double cy = Math.max(b.minY, Math.min(eye.y, b.maxY));
      double cz = Math.max(b.minZ, Math.min(eye.z, b.maxZ));
      this.reach = eye.distanceTo(new Vec3(cx, cy, cz));
      this.last = System.currentTimeMillis();
   }

   @Override
   protected String title() {
      return "Reach";
   }

   @Override
   protected String value(final Minecraft mc, final boolean preview) {
      if (this.reach < 0 || System.currentTimeMillis() - this.last > 5000) return preview ? "2.94 blocks" : "None";
      return Math.round(this.reach * 100) / 100.0 + " blocks";
   }
}

package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** MountOpacity: hide the mount you're riding so it doesn't block your view. */
public final class MountOpacity extends Module {
   public final Setting.Bool firstPersonOnly;

   public MountOpacity() {
      super("mountopacity", "MountOpacity", "Hide your mount while riding.", Category.VISUAL, "MountOpacity", false);
      this.firstPersonOnly = this.add(new Setting.Bool("first_person", "First Person Only", "", true));
   }

   public boolean hide(final Entity e) {
      Minecraft mc = Minecraft.getInstance();
      if (!this.on() || mc.player == null || e != mc.player.getVehicle()) return false;
      return !this.firstPersonOnly.get() || mc.options.getCameraType().isFirstPerson();
   }
}

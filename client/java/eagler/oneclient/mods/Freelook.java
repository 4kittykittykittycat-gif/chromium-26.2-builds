package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** Freelook: look around your player without changing where you are facing. */
public final class Freelook extends Module {
   public final Setting.Key key;
   public final Setting.Choice mode;
   public final Setting.Choice perspective;
   public final Setting.Bool invertPitch;
   private boolean active;
   private boolean toggled;
   private float yaw;
   private float pitch;
   private CameraType previous;

   public Freelook() {
      super("freelook", "Freelook", "Hold a key to look around without turning.", Category.PVP, "Freelook", true);
      this.key = this.add(new Setting.Key("key", "Freelook Key", "", 342));
      this.mode = this.add(new Setting.Choice("mode", "Mode", "", 0, "Hold", "Toggle"));
      this.perspective = this.add(new Setting.Choice("perspective", "Perspective", "Camera used while free looking.", 0, "Third Person Back", "Third Person Front", "First Person"));
      this.invertPitch = this.add(new Setting.Bool("invert", "Invert Pitch", "", false));
   }

   public boolean active() {
      return this.active;
   }

   public float yaw() {
      return this.yaw;
   }

   public float pitch() {
      return this.pitch;
   }

   @Override
   public boolean onKey(final Minecraft mc, final int k, final boolean pressed) {
      if (!this.on() || k < 0 || k != this.key.get()) return false;
      boolean want;
      if (this.mode.get() == 0) {
         want = pressed;
      } else {
         if (!pressed) return true;
         want = !this.toggled;
         this.toggled = want;
      }
      if (want && !this.active) this.start(mc);
      else if (!want && this.active) this.stop(mc);
      return true;
   }

   private void start(final Minecraft mc) {
      if (mc.player == null) return;
      this.yaw = mc.player.getYRot();
      this.pitch = mc.player.getXRot();
      this.previous = mc.options.getCameraType();
      CameraType wanted = this.perspective.get() == 1 ? CameraType.THIRD_PERSON_FRONT : this.perspective.get() == 2 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK;
      if (wanted != this.previous) mc.options.setCameraType(wanted);
      this.active = true;
   }

   private void stop(final Minecraft mc) {
      this.active = false;
      this.toggled = false;
      if (this.previous != null && mc.options.getCameraType() != this.previous) mc.options.setCameraType(this.previous);
      this.previous = null;
   }

   @Override
   protected void onDisable() {
      if (this.active) this.stop(Minecraft.getInstance());
   }

   @Override
   public void tick(final Minecraft mc) {
      if (this.active && mc.player == null) this.stop(mc);
   }

   public boolean turn(final double dx, final double dy) {
      if (!this.active) return false;
      this.yaw += (float)dx * 0.15F;
      this.pitch += (float)(this.invertPitch.get() ? -dy : dy) * 0.15F;
      if (this.pitch > 90.0F) this.pitch = 90.0F;
      if (this.pitch < -90.0F) this.pitch = -90.0F;
      return true;
   }
}

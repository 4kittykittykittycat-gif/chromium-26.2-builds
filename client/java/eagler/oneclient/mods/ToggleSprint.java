package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** PolySprint: toggle sprint and sneak (drives vanilla's toggle options) plus always-sprint. */
public final class ToggleSprint extends Module {
   public final Setting.Bool toggleSprint;
   public final Setting.Bool toggleSneak;
   public final Setting.Bool alwaysSprint;
   private boolean applied;

   public ToggleSprint() {
      super("polysprint", "PolySprint", "Toggle sprint and sneak with one press.", Category.PVP, "PolySprint", true);
      this.toggleSprint = this.add(new Setting.Bool("toggle_sprint", "Toggle Sprint", "Press sprint once to keep sprinting.", true));
      this.toggleSneak = this.add(new Setting.Bool("toggle_sneak", "Toggle Sneak", "Press sneak once to keep sneaking.", false));
      this.alwaysSprint = this.add(new Setting.Bool("always_sprint", "Always Sprint", "Sprint whenever you walk forward.", false));
      this.toggleSprint.onChange(s -> this.applied = false);
      this.toggleSneak.onChange(s -> this.applied = false);
   }

   @Override
   protected void onEnable() {
      this.applied = false;
   }

   @Override
   protected void onDisable() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.options != null) {
         mc.options.toggleSprint().set(false);
         mc.options.toggleCrouch().set(false);
         mc.options.save();
      }
      this.applied = true;
   }

   @Override
   public void tick(final Minecraft mc) {
      Options o = mc.options;
      if (!this.applied) {
         this.applied = true;
         boolean changed = false;
         if (o.toggleSprint().get() != this.toggleSprint.get()) {
            o.toggleSprint().set(this.toggleSprint.get());
            changed = true;
         }
         if (o.toggleCrouch().get() != this.toggleSneak.get()) {
            o.toggleCrouch().set(this.toggleSneak.get());
            changed = true;
         }
         if (changed) o.save();
      }
      if (this.alwaysSprint.get() && mc.player != null && mc.gui.screen() == null && o.keyUp.isDown() && !o.keySprint.isDown()) {
         mc.player.setSprinting(true);
      }
   }

   /** Text for the sprint status HUD, or null when idle. */
   public String status(final Minecraft mc) {
      if (mc.player == null) return null;
      Options o = mc.options;
      if (o.toggleCrouch().get() && o.keyShift.isDown()) return "Sneaking (Toggled)";
      if (mc.player.isShiftKeyDown()) return "Sneaking (Key Held)";
      if (o.toggleSprint().get() && o.keySprint.isDown()) return "Sprinting (Toggled)";
      if (this.alwaysSprint.get() && mc.player.isSprinting()) return "Sprinting (Always)";
      if (mc.player.isSprinting()) return "Sprinting (Vanilla)";
      return null;
   }
}

package eagler.oneclient;

import eagler.oneclient.config.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * A OneClient feature ("mod" in the OneClient UI). Each one is the native counterpart of a
 * Fabric mod from the OneClient 26.2 bundles; {@link #origin} names that mod.
 */
public abstract class Module {
   public enum Category {
      HUD("HUD"),
      PVP("PvP"),
      QOL("QoL"),
      VISUAL("Visual"),
      UTILITY("Utility");

      public final String label;

      Category(final String label) {
         this.label = label;
      }
   }

   public final String id;
   public final String name;
   public final String description;
   public final Category category;
   public final String origin;
   public final Setting.Bool enabled;
   private final boolean defaultOn;
   /** Starred in the mods menu (listed first, and under Favorites). */
   public final Setting.Bool favorite;
   private final List<Setting> settings = new ArrayList<>();
   private final List<Setting> view = Collections.unmodifiableList(this.settings);

   protected Module(final String id, final String name, final String description, final Category category, final String origin, final boolean enabledByDefault) {
      this.id = id;
      this.name = name;
      this.description = description;
      this.category = category;
      this.origin = origin;
      this.defaultOn = enabledByDefault;
      this.enabled = new Setting.Bool("enabled", "Enabled", "Turn this mod on or off.", enabledByDefault);
      this.enabled.bind(id);
      this.enabled.onChange(s -> {
         if (this.enabled.get()) this.onEnable();
         else this.onDisable();
      });
      this.favorite = new Setting.Bool("favorite", "Favorite", "", false);
      this.favorite.bind(id);
   }

   protected final <T extends Setting> T add(final T setting) {
      setting.bind(this.id);
      this.settings.add(setting);
      return setting;
   }

   public final List<Setting> settings() {
      return this.view;
   }

   public final boolean enabledByDefault() {
      return this.defaultOn;
   }

   public final boolean on() {
      return this.enabled.get();
   }

   public void load() {
      this.enabled.load();
      this.favorite.load();
      for (Setting s : this.settings) s.load();
   }

   /** Re-reads every setting (profile switch) and re-applies the module's state. */
   final void reload() {
      boolean was = this.on();
      try {
         if (was) this.onDisable();
      } catch (Throwable t) {
         System.err.println("[OneClient] " + this.id + " failed to stop: " + t);
      }
      this.load();
      if (this.on()) this.onEnableSilently();
   }

   /** Settings shown on the settings page. */
   public final List<Setting> visibleSettings() {
      List<Setting> out = new ArrayList<>();
      for (Setting s : this.settings) if (!s.hidden) out.add(s);
      return out;
   }

   /**
    * A key went down or up while no menu is open (called for every module, enabled or not, so a
    * key can also switch its module on). Return true to keep the press from reaching vanilla.
    */
   public boolean onKey(final Minecraft mc, final int key, final boolean pressed) {
      return false;
   }

   /** Called every client tick while enabled. */
   public void tick(final Minecraft mc) {
   }

   protected void onEnable() {
   }

   /** Applies an enabled module's state at startup, after its settings were loaded. */
   final void onEnableSilently() {
      try {
         this.onEnable();
      } catch (Throwable t) {
         System.err.println("[OneClient] " + this.id + " failed to start: " + t);
      }
   }

   /** False for the core module, which has no on/off switch. */
   public boolean canDisable() {
      return true;
   }

   protected void onDisable() {
   }

   /** Whether this module has anything to show on the settings page beyond the on/off switch. */
   public boolean hasSettings() {
      for (Setting s : this.settings) if (!s.hidden) return true;
      return false;
   }
}

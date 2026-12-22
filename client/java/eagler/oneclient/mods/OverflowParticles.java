package eagler.oneclient.mods;

import eagler.oneclient.Module;
import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** OverflowParticles: more hit particles, always crits/sharpness, hide noisy particle types. */
public final class OverflowParticles extends Module {
   public final Setting.Slider multiplier;
   public final Setting.Bool alwaysCrit;
   public final Setting.Bool alwaysSharp;
   public final Setting.Bool hideExplosions;
   public final Setting.Bool hidePotion;
   public final Setting.Bool hideWeather;
   public final Setting.Bool hideAmbient;

   public OverflowParticles() {
      super("overflowparticles", "OverflowParticles", "Particle multiplier and filters.", Category.VISUAL, "OverflowParticles", false);
      this.multiplier = this.add(new Setting.Slider("multiplier", "Hit Particle Multiplier", "Extra crit/sharpness particles per hit.", 1, 10, 1, 1, "x")).in("Hits");
      this.alwaysCrit = this.add(new Setting.Bool("always_crit", "Always Crit Particles", "", false)).in("Hits");
      this.alwaysSharp = this.add(new Setting.Bool("always_sharp", "Always Sharpness Particles", "", false)).in("Hits");
      this.hideExplosions = this.add(new Setting.Bool("explosions", "Hide Explosions", "", false)).in("Hide");
      this.hidePotion = this.add(new Setting.Bool("potion", "Hide Potion Swirls", "", false)).in("Hide");
      this.hideWeather = this.add(new Setting.Bool("weather", "Hide Rain Splashes", "", false)).in("Hide");
      this.hideAmbient = this.add(new Setting.Bool("ambient", "Hide Ambient Particles", "Ash, spores and similar.", false)).in("Hide");
   }

   public boolean block(final ParticleOptions options) {
      if (!this.on()) return false;
      Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType());
      if (id == null) return false;
      String p = id.getPath();
      if (this.hideExplosions.get() && p.contains("explosion")) return true;
      if (this.hidePotion.get() && (p.equals("entity_effect") || p.equals("effect") || p.equals("instant_effect"))) return true;
      if (this.hideWeather.get() && (p.equals("rain") || p.equals("dripping_water") || p.equals("splash"))) return true;
      return this.hideAmbient.get() && (p.contains("ash") || p.contains("spore") || p.equals("mycelium") || p.equals("white_ash"));
   }

   public void onAttack(final Minecraft mc, final Entity target) {
      if (!this.on() || mc.particleEngine == null) return;
      int n = this.multiplier.getI();
      boolean crit = this.alwaysCrit.get();
      boolean sharp = this.alwaysSharp.get();
      for (int i = 0; i < n; i++) {
         if (crit || i > 0) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
         if (sharp || i > 0) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
      }
   }
}

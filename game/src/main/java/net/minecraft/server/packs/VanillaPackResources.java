package net.minecraft.server.packs;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;

public class VanillaPackResources {
   // Eagler 26.4: widened from FixedPathPackResources so the browser can serve the built-in
   // pack from the in-RAM EPK asset map (net.lax1dude...minecraft.EaglerEPKPackResources).
   private final PackResources fullResources;
   private final List<PackResources> resourceLayers;

   public VanillaPackResources(final PackResources fullResources, final List<PackResources> resourceLayers) {
      this.fullResources = fullResources;
      this.resourceLayers = resourceLayers;
   }

   public void listRawPaths(final PackType type, final Identifier resource, final Consumer<Path> output) {
      if (this.fullResources instanceof FixedPathPackResources fixed) {
         fixed.listRawPaths(type, resource, output);
      }
   }

   public PackResources fullResources() {
      return this.fullResources;
   }

   public Pack.ResourcesSupplier asResourcesSupplier() {
      return new Pack.ResourcesSupplier() {
         @Override
         public PackMetadataResources openMetadata(final PackLocationInfo location) {
            return VanillaPackResources.this.fullResources;
         }

         @Override
         public Stream<PackResources> openResources(final PackLocationInfo location, final Pack.Metadata metadata) {
            return VanillaPackResources.this.resourceLayers.stream();
         }
      };
   }

   public ResourceManager asResourceManager() {
      FallbackResourceManager vanillaOnlyResourceManager = new FallbackResourceManager(PackType.CLIENT_RESOURCES, "minecraft");
      vanillaOnlyResourceManager.push(this.fullResources);
      return vanillaOnlyResourceManager;
   }
}

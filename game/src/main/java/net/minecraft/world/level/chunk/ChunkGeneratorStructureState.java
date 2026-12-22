package net.minecraft.world.level.chunk;

import com.google.common.base.Stopwatch;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class ChunkGeneratorStructureState {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final RandomState randomState;
   private final BiomeSource biomeSource;
   private final long levelSeed;
   private final long concentricRingsSeed;
   private final Map<Structure, List<StructurePlacement>> placementsForStructure = new Object2ObjectOpenHashMap();
   private final Map<ConcentricRingsStructurePlacement, CompletableFuture<List<ChunkPos>>> ringPositions = new Object2ObjectArrayMap();
   private boolean hasGeneratedPositions;
   private final ChunkPos origin;
   private final List<Holder<StructureSet>> possibleStructureSets;

   public static ChunkGeneratorStructureState createForFlat(
      final RandomState randomState,
      final long levelSeed,
      final ChunkPos origin,
      final BiomeSource biomeSource,
      final Stream<Holder<StructureSet>> structureOverrides
   ) {
      List<Holder<StructureSet>> structures = structureOverrides.filter(structureSet -> hasBiomesForStructureSet(structureSet.value(), biomeSource)).toList();
      return new ChunkGeneratorStructureState(randomState, biomeSource, levelSeed, origin, 0L, structures);
   }

   public static ChunkGeneratorStructureState createForNormal(
      final RandomState randomState, final long levelSeed, final ChunkPos origin, final BiomeSource biomeSource, final HolderLookup<StructureSet> allStructures
   ) {
      List<Holder<StructureSet>> structures = allStructures.listElements()
         .filter(structureSet -> hasBiomesForStructureSet(structureSet.value(), biomeSource))
         .collect(Collectors.toUnmodifiableList());
      return new ChunkGeneratorStructureState(randomState, biomeSource, levelSeed, origin, levelSeed, structures);
   }

   private static boolean hasBiomesForStructureSet(final StructureSet structureSet, final BiomeSource biomeSource) {
      Stream<Holder<Biome>> structureBiomes = structureSet.structures().stream().flatMap(entry -> {
         Structure structure = entry.structure().value();
         return structure.biomes().stream();
      });
      return structureBiomes.anyMatch(biomeSource.possibleBiomes()::contains);
   }

   private ChunkGeneratorStructureState(
      final RandomState randomState,
      final BiomeSource biomeSource,
      final long levelSeed,
      final ChunkPos origin,
      final long concentricRingsSeed,
      final List<Holder<StructureSet>> possibleStructureSets
   ) {
      this.randomState = randomState;
      this.levelSeed = levelSeed;
      this.origin = origin;
      this.biomeSource = biomeSource;
      this.concentricRingsSeed = concentricRingsSeed;
      this.possibleStructureSets = possibleStructureSets;
   }

   public List<Holder<StructureSet>> possibleStructureSets() {
      return this.possibleStructureSets;
   }

   private void generatePositions() {
      Set<Holder<Biome>> possibleBiomes = this.biomeSource.possibleBiomes();
      this.possibleStructureSets().forEach(setHolder -> {
         StructureSet set = setHolder.value();
         boolean hasAnyPlaceableStructures = false;

         for (StructureSet.StructureSelectionEntry entry : set.structures()) {
            Structure structure = entry.structure().value();
            if (structure.biomes().stream().anyMatch(possibleBiomes::contains)) {
               this.placementsForStructure.computeIfAbsent(structure, s -> new ArrayList<>()).add(set.placement());
               hasAnyPlaceableStructures = true;
            }
         }

         if (hasAnyPlaceableStructures && set.placement() instanceof ConcentricRingsStructurePlacement ringsPlacement) {
            if (net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isBrowserRuntime()) {
               this.eaglerLazyRings.put(ringsPlacement, new EaglerLazyRings(ringsPlacement));
            } else {
               this.ringPositions.put(ringsPlacement, this.generateRingPositions((Holder<StructureSet>)setHolder, ringsPlacement));
            }
         }
      });
   }

   private CompletableFuture<List<ChunkPos>> generateRingPositions(final Holder<StructureSet> structureSet, final ConcentricRingsStructurePlacement placement) {
      if (placement.count() == 0) {
         return CompletableFuture.completedFuture(List.of());
      }

      Stopwatch stopwatch = Stopwatch.createStarted(Util.TICKER);
      int distance = placement.distance();
      int count = placement.count();
      List<CompletableFuture<ChunkPos>> tasks = new ArrayList<>(count);
      int spread = placement.spread();
      HolderSet<Biome> preferredBiomes = placement.preferredBiomes();
      RandomSource random = RandomSource.create();
      random.setSeed(this.concentricRingsSeed);
      double angle = random.nextDouble() * Math.PI * 2.0;
      int positionInCircle = 0;
      int circle = 0;

      for (int i = 0; i < count; i++) {
         double dist = 4 * distance + distance * circle * 6 + (random.nextDouble() - 0.5) * (distance * 2.5);
         int initialX = (int)Math.round(Math.cos(angle) * dist);
         int initialZ = (int)Math.round(Math.sin(angle) * dist);
         RandomSource biomeSearchGenerator = random.fork();
         tasks.add(
            CompletableFuture.supplyAsync(
               () -> {
                  Pair<BlockPos, Holder<Biome>> closestBiome = this.biomeSource
                     .findBiomeHorizontal(
                        SectionPos.sectionToBlockCoord(initialX, 8),
                        0,
                        SectionPos.sectionToBlockCoord(initialZ, 8),
                        112,
                        preferredBiomes::contains,
                        biomeSearchGenerator,
                        this.randomState
                     );
                  if (closestBiome != null) {
                     BlockPos position = (BlockPos)closestBiome.getFirst();
                     return new ChunkPos(SectionPos.blockToSectionCoord(position.getX()), SectionPos.blockToSectionCoord(position.getZ()));
                  } else {
                     return new ChunkPos(initialX, initialZ);
                  }
               },
               Util.backgroundExecutor().forName("structureRings")
            )
         );
         angle += (Math.PI * 2) / spread;
         if (++positionInCircle == spread) {
            circle++;
            positionInCircle = 0;
            spread += 2 * spread / (circle + 1);
            spread = Math.min(spread, count - i);
            angle += random.nextDouble() * Math.PI * 2.0;
         }
      }

      return Util.sequence(tasks).thenApply(ringPositions -> {
         double elapsedSeconds = stopwatch.stop().elapsed(TimeUnit.MILLISECONDS) / 1000.0;
         LOGGER.debug("Calculation for {} took {}s", structureSet, elapsedSeconds);
         return ringPositions;
      });
   }

   /**
    * Eagler: stronghold rings without searching all of them up front. Vanilla starts 128 biome
    * searches when the overworld loads and every structure-start check joins them, so a one-thread
    * browser server can't generate its first chunk until all are done. The initial positions and
    * forked randoms are computed in exactly vanilla's order; each position's biome search runs the
    * first time a chunk within its search reach is checked, so results are identical.
    */
   private final Map<ConcentricRingsStructurePlacement, EaglerLazyRings> eaglerLazyRings = new Object2ObjectArrayMap<>();

   public @Nullable Boolean eaglerIsRingChunk(final ConcentricRingsStructurePlacement placement, final int chunkX, final int chunkZ) {
      this.ensureStructuresGenerated();
      EaglerLazyRings lazy = this.eaglerLazyRings.get(placement);
      return lazy == null ? null : lazy.contains(chunkX, chunkZ);
   }

   private final class EaglerLazyRings {
      private final int[] initialX;
      private final int[] initialZ;
      private final RandomSource[] searchRandoms;
      private final ChunkPos[] resolved;
      private final HolderSet<Biome> preferredBiomes;
      private @Nullable List<ChunkPos> all;

      EaglerLazyRings(final ConcentricRingsStructurePlacement placement) {
         int count = placement.count();
         this.initialX = new int[count];
         this.initialZ = new int[count];
         this.searchRandoms = new RandomSource[count];
         this.resolved = new ChunkPos[count];
         this.preferredBiomes = placement.preferredBiomes();
         int distance = placement.distance();
         int spread = placement.spread();
         RandomSource random = RandomSource.create();
         random.setSeed(ChunkGeneratorStructureState.this.concentricRingsSeed);
         double angle = random.nextDouble() * Math.PI * 2.0;
         int positionInCircle = 0;
         int circle = 0;
         for (int i = 0; i < count; i++) {
            double dist = 4 * distance + distance * circle * 6 + (random.nextDouble() - 0.5) * (distance * 2.5);
            this.initialX[i] = (int)Math.round(Math.cos(angle) * dist);
            this.initialZ[i] = (int)Math.round(Math.sin(angle) * dist);
            this.searchRandoms[i] = random.fork();
            angle += (Math.PI * 2) / spread;
            if (++positionInCircle == spread) {
               circle++;
               positionInCircle = 0;
               spread += 2 * spread / (circle + 1);
               spread = Math.min(spread, count - i);
               angle += random.nextDouble() * Math.PI * 2.0;
            }
         }
      }

      private synchronized ChunkPos resolve(final int i) {
         ChunkPos pos = this.resolved[i];
         if (pos == null) {
            int x = this.initialX[i];
            int z = this.initialZ[i];
            HolderSet<Biome> preferred = this.preferredBiomes;
            Pair<BlockPos, Holder<Biome>> closestBiome = ChunkGeneratorStructureState.this.biomeSource.findBiomeHorizontal(
               SectionPos.sectionToBlockCoord(x, 8), 0, SectionPos.sectionToBlockCoord(z, 8), 112, preferred::contains,
               this.searchRandoms[i], ChunkGeneratorStructureState.this.randomState
            );
            pos = closestBiome != null
               ? new ChunkPos(SectionPos.blockToSectionCoord(closestBiome.getFirst().getX()), SectionPos.blockToSectionCoord(closestBiome.getFirst().getZ()))
               : new ChunkPos(x, z);
            this.resolved[i] = pos;
         }
         return pos;
      }

      boolean contains(final int chunkX, final int chunkZ) {
         // a search moves a position at most 112 blocks (7 chunks) from its initial chunk centre
         for (int i = 0; i < this.initialX.length; i++) {
            if (Math.abs(this.initialX[i] - chunkX) <= 8 && Math.abs(this.initialZ[i] - chunkZ) <= 8) {
               ChunkPos pos = this.resolve(i);
               if (pos.x() == chunkX && pos.z() == chunkZ) {
                  return true;
               }
            }
         }
         return false;
      }

      synchronized List<ChunkPos> all() {
         if (this.all == null) {
            List<ChunkPos> list = new ArrayList<>(this.initialX.length);
            for (int i = 0; i < this.initialX.length; i++) {
               list.add(this.resolve(i));
            }
            this.all = List.copyOf(list);
         }
         return this.all;
      }
   }

   public ChunkPos getDimensionOrigin() {
      return this.origin;
   }

   public void ensureStructuresGenerated() {
      if (!this.hasGeneratedPositions) {
         this.generatePositions();
         this.hasGeneratedPositions = true;
      }
   }

   public @Nullable List<ChunkPos> getRingPositionsFor(final ConcentricRingsStructurePlacement placement) {
      this.ensureStructuresGenerated();
      EaglerLazyRings lazy = this.eaglerLazyRings.get(placement);
      if (lazy != null) {
         return lazy.all();
      }
      CompletableFuture<List<ChunkPos>> result = this.ringPositions.get(placement);
      return result != null ? result.join() : null;
   }

   public List<StructurePlacement> getPlacementsForStructure(final Holder<Structure> structure) {
      this.ensureStructuresGenerated();
      return this.placementsForStructure.getOrDefault(structure.value(), List.of());
   }

   public RandomState randomState() {
      return this.randomState;
   }

   public boolean hasStructureChunkInRange(final Holder<StructureSet> structureSet, final int sourceX, final int sourceZ, final int range) {
      StructurePlacement placement = structureSet.value().placement();

      for (int testX = sourceX - range; testX <= sourceX + range; testX++) {
         for (int testZ = sourceZ - range; testZ <= sourceZ + range; testZ++) {
            if (placement.isStructureChunk(this, testX, testZ)) {
               return true;
            }
         }
      }

      return false;
   }

   public long getLevelSeed() {
      return this.levelSeed;
   }
}

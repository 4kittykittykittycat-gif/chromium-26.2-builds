package net.minecraft.client.renderer.chunk;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.DeviceLimits;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import org.jspecify.annotations.Nullable;

public abstract class ChunkSectionsToRender {
   private final int maxIndicesRequired;
   private final GpuBufferSlice terrainTransformUBO;

   private ChunkSectionsToRender(final GpuBufferSlice terrainTransformUBO, final int maxIndicesRequired) {
      this.maxIndicesRequired = maxIndicesRequired;
      this.terrainTransformUBO = terrainTransformUBO;
   }

   protected abstract void render(
      final ChunkSectionLayer layer,
      final RenderPass renderPass,
      @Nullable GpuBuffer defaultIndexBuffer,
      @Nullable IndexType defaultIndexType,
      boolean improvedFog,
      boolean cloudsInFog,
      boolean wireframe,
      @Nullable OitStage oitStage,
      final boolean hasWaterMask
   );

   public void renderGroup(
      final ChunkSectionLayerGroup group,
      final RenderPass renderPass,
      final GpuSampler sampler,
      final GpuTextureView atlas,
      final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
      final boolean wireframe,
      final boolean hasWaterMask
   ) {
      GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
      GpuTextureView lightmap = gameRenderer.lightmap();
      this.renderLayers(group.layers(), sampler, renderPass, atlas, lightmap, improvedFogTextures, wireframe, null, hasWaterMask);
   }

   public void renderLayers(
      final ChunkSectionLayer[] layers,
      final GpuSampler sampler,
      final RenderPass renderPass,
      final GpuTextureView atlas,
      final GpuTextureView lightmap,
      final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
      final boolean wireframe,
      final @Nullable OitStage oitStage,
      final boolean hasWaterMask
   ) {
      RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
      GpuBuffer defaultIndexBuffer = this.maxIndicesRequired == 0 ? null : autoIndices.getBuffer();
      IndexType defaultIndexType = this.maxIndicesRequired == 0 ? null : autoIndices.type();
      GpuSampler nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      renderPass.setUniform("TerrainUniform", this.terrainTransformUBO);
      renderPass.setUniform("Sampler0", atlas, sampler);
      renderPass.setUniform("Sampler2", lightmap, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
      boolean improvedFog = improvedFogTextures != null;
      boolean cloudsInFog = improvedFog && improvedFogTextures.cloudsView() != null;
      if (improvedFog) {
         renderPass.setUniform("SkySampler", improvedFogTextures.skyView(), nearestSampler);
         if (cloudsInFog) {
            renderPass.setUniform("CloudsSampler", improvedFogTextures.cloudsView(), nearestSampler);
            renderPass.setUniform("CloudsDepthSampler", improvedFogTextures.cloudsDepthView(), nearestSampler);
         }
      }

      for (ChunkSectionLayer layer : layers) {
         renderPass.pushDebugGroup(() -> "Terrain layer: " + layer.label());
         this.render(layer, renderPass, defaultIndexBuffer, defaultIndexType, improvedFog, cloudsInFog, wireframe, oitStage, hasWaterMask);
         renderPass.popDebugGroup();
      }
   }

   public static final class DrawIndirect extends ChunkSectionsToRender {
      private final EnumMap<ChunkSectionLayer, List<ChunkSectionsToRender.GpuMultiDrawIndexedIndirect>> drawGroupsPerLayer;
      private final GpuBufferSlice chunkSectionInfos;

      public DrawIndirect(
         final GpuBufferSlice terrainTransformUBO,
         final EnumMap<ChunkSectionLayer, List<ChunkSectionsToRender.GpuMultiDrawIndexedIndirect>> drawGroupsPerLayer,
         final int maxIndicesRequired,
         final GpuBufferSlice chunkSectionInfos
      ) {
         super(terrainTransformUBO, maxIndicesRequired);
         this.drawGroupsPerLayer = drawGroupsPerLayer;
         this.chunkSectionInfos = chunkSectionInfos;
      }

      @Override
      protected void render(
         final ChunkSectionLayer layer,
         final RenderPass renderPass,
         final @Nullable GpuBuffer defaultIndexBuffer,
         final @Nullable IndexType defaultIndexType,
         final boolean improvedFog,
         final boolean cloudsInFog,
         final boolean wireframe,
         final @Nullable OitStage oitStage,
         final boolean hasWaterMask
      ) {
         renderPass.setPipeline(
            RenderSystem.getCompiledPipeline(layer.pipeline(true, improvedFog, cloudsInFog, wireframe, oitStage, hasWaterMask), renderPass.activeSubpass())
         );
         DeviceLimits deviceLimits = RenderSystem.getDevice().getDeviceInfo().limits();
         int maxDrawIndirectDrawCount = deviceLimits.maxDrawIndirectDrawCount();
         List<ChunkSectionsToRender.GpuMultiDrawIndexedIndirect> drawGroups = this.drawGroupsPerLayer.get(layer);
         if (!drawGroups.isEmpty()) {
            renderPass.setVertexBuffer(0, this.chunkSectionInfos);
         }

         for (ChunkSectionsToRender.GpuMultiDrawIndexedIndirect indirectDraw : drawGroups) {
            if (indirectDraw.drawCount() > 0) {
               renderPass.setUniform("TerrainVertexBuffer", indirectDraw.vertexBuffer);
               IndexType indexType = indirectDraw.indexType() == null ? defaultIndexType : indirectDraw.indexType();
               renderPass.setIndexBuffer(indirectDraw.indexBuffer() == null ? defaultIndexBuffer : indirectDraw.indexBuffer().buffer(), indexType);
               GpuBuffer buffer = indirectDraw.indirectCommandBuffer.buffer();
               long startOffset = indirectDraw.indirectCommandBuffer().offset();
               int remainingDrawCount = indirectDraw.drawCount();

               while (remainingDrawCount > 0) {
                  int passDrawCount = Integer.min(remainingDrawCount, maxDrawIndirectDrawCount);
                  long length = passDrawCount * 20L;
                  GpuBufferSlice passSlice = buffer.slice(startOffset, length);
                  renderPass.drawIndexedIndirect(passSlice, passDrawCount);
                  remainingDrawCount -= passDrawCount;
                  startOffset += length;
               }
            }
         }
      }
   }

   public static final class DrawSeparate extends ChunkSectionsToRender {
      private final Map<ChunkSectionLayer, List<ChunkSectionsToRender.DrawSeparateDrawGroup>> drawGroupsPerLayer;
      private final GpuBufferSlice[] chunkSectionInfos;
      /** Eagler: per-frame section buffer for the batched (gl_DrawID) terrain path, or null. */
      public @Nullable GpuBuffer eaglerSectionBuffer;

      public DrawSeparate(
         final GpuBufferSlice terrainTransformUBO,
         final Map<ChunkSectionLayer, List<ChunkSectionsToRender.DrawSeparateDrawGroup>> drawGroupsPerLayer,
         final int maxIndicesRequired,
         final GpuBufferSlice[] chunkSectionInfos
      ) {
         super(terrainTransformUBO, maxIndicesRequired);
         this.drawGroupsPerLayer = drawGroupsPerLayer;
         this.chunkSectionInfos = chunkSectionInfos;
      }

      @Override
      protected void render(
         final ChunkSectionLayer layer,
         final RenderPass renderPass,
         final @Nullable GpuBuffer defaultIndexBuffer,
         final @Nullable IndexType defaultIndexType,
         final boolean improvedFog,
         final boolean cloudsInFog,
         final boolean wireframe,
         final @Nullable OitStage oitStage,
         final boolean hasWaterMask
      ) {
         renderPass.setPipeline(
            RenderSystem.getCompiledPipeline(layer.pipeline(false, improvedFog, cloudsInFog, wireframe, oitStage, hasWaterMask), renderPass.activeSubpass())
         );

         for (ChunkSectionsToRender.DrawSeparateDrawGroup drawGroup : this.drawGroupsPerLayer.get(layer)) {
            if (!drawGroup.draws.isEmpty() || (drawGroup.eaglerGroup() != null && drawGroup.eaglerGroup().counts.length > 0)) {
               renderPass.setUniform("TerrainVertexBuffer", drawGroup.vertexBuffer);
               IndexType indexType = drawGroup.indexType() == null ? defaultIndexType : drawGroup.indexType();
               renderPass.setIndexBuffer(drawGroup.indexBuffer() == null ? defaultIndexBuffer : drawGroup.indexBuffer().buffer(), indexType);
               net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.Group eg = drawGroup.eaglerGroup();
               if (eg != null && this.eaglerSectionBuffer != null && renderPass instanceof com.mojang.renderpearl.frontend.FrontendRenderPass frp) {
                  int total = eg.counts.length;
                  for (int start = 0; start < total; start += net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.BATCH) {
                     int n = Math.min(net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.BATCH, total - start);
                     renderPass.setUniform(
                        "ChunkSection", net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.batchSlice(this.eaglerSectionBuffer, eg.firstEntry + start)
                     );
                     frp.eaglerMultiDrawIndexed(eg.counts, eg.firstIndices, start, n);
                  }
               } else {
                  renderPass.drawMultipleIndexed(drawGroup.draws, List.of("ChunkSection"), this.chunkSectionInfos);
               }
            }
         }
      }
   }

   public record DrawSeparateDrawGroup(
      GpuBufferSlice vertexBuffer,
      @Nullable GpuBufferSlice indexBuffer,
      @Nullable IndexType indexType,
      List<RenderPass.Draw<GpuBufferSlice[]>> draws,
      net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.@Nullable Group eaglerGroup
   ) {
      public DrawSeparateDrawGroup(
         final GpuBufferSlice vertexBuffer, final @Nullable GpuBufferSlice indexBuffer, final @Nullable IndexType indexType, final List<RenderPass.Draw<GpuBufferSlice[]>> draws
      ) {
         this(vertexBuffer, indexBuffer, indexType, draws, null);
      }
   }

   public record GpuMultiDrawIndexedIndirect(
      GpuBufferSlice vertexBuffer, @Nullable GpuBufferSlice indexBuffer, @Nullable IndexType indexType, GpuBufferSlice indirectCommandBuffer, int drawCount
   ) {
   }

   public record ImprovedFogTextures(GpuTextureView skyView, @Nullable GpuTextureView cloudsView, @Nullable GpuTextureView cloudsDepthView) {
   }
}

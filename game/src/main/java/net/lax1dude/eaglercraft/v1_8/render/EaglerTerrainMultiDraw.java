/*
 * Copyright (c) 2026 Eaglercraft 26.4 port (maz_35). All Rights Reserved.
 */
package net.lax1dude.eaglercraft.v1_8.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Terrain multi-draw for the WebGL2 backend (WEBGL_multi_draw).
 *
 * Vanilla draws every chunk section with its own drawElements call and its own ChunkSection
 * uniform-buffer bind. In the browser each of those is a JS to GPU-process round trip, which is
 * what caps the frame rate on fast GPUs. When the extension is available the WebGL2 shader
 * translator turns the terrain shaders' ChunkSection block into an array indexed by gl_DrawID,
 * and one multiDrawElementsWEBGL call draws up to {@link #BATCH} sections.
 *
 * Section data is laid out here, once per frame, into a dedicated uniform buffer: each draw
 * group starts on a uniform-offset-aligned entry and its draws follow in draw order.
 */
public final class EaglerTerrainMultiDraw {

	/** Implemented by render-pass backends that can issue the batched draw. */
	public interface Backend {
		void eaglerMultiDrawIndexed(int[] counts, int[] firstIndices, int start, int n, int baseVertex);
	}

	/** std140 size of one ChunkSection entry (ivec3, float, ivec2 + padding to 32). */
	public static final int SECTION_STRIDE = 32;
	/** Sections per multi-draw call; the translated uniform block holds this many entries. */
	public static final int BATCH = 256;

	/** Set by the WebGL2 device once the extension is enabled; read by the shader translator. */
	public static volatile boolean enabled = false;
	/** Entries per uniform-offset-alignment step (e.g. 256-byte alignment = 8 entries). */
	public static int alignEntries = 8;

	private static final int RING = 3;
	private static final GpuBuffer[] buffers = new GpuBuffer[RING];
	private static int ringIndex = 0;
	private static ByteBuffer scratch = ByteBuffer.allocateDirect(64 * 1024).order(ByteOrder.LITTLE_ENDIAN);

	private EaglerTerrainMultiDraw() {
	}

	/** Collects the per-draw data of one frame before it is uploaded. */
	public static final class FrameBuilder {
		private int entries = 0;

		/** Reserves room for a group of {@code n} draws; returns its first entry index. */
		public int beginGroup(final int n) {
			int a = Math.max(1, alignEntries);
			int start = (this.entries + a - 1) / a * a;
			this.entries = start + n;
			ensureScratch((long) (this.entries + BATCH + a) * SECTION_STRIDE);
			return start;
		}

		public void put(final int entry, final int x, final int y, final int z, final float visibility, final int bufferStart, final int bakedStart) {
			int p = entry * SECTION_STRIDE;
			scratch.putInt(p, x).putInt(p + 4, y).putInt(p + 8, z).putFloat(p + 12, visibility).putInt(p + 16, bufferStart).putInt(p + 20, bakedStart)
					.putInt(p + 24, 0).putInt(p + 28, 0);
		}

		/** Uploads everything; the returned buffer stays valid for this frame's terrain draws. */
		public GpuBuffer upload() {
			int a = Math.max(1, alignEntries);
			// Padding after the last entry so binding a full BATCH-sized block never runs past the end.
			long bytes = (long) (((this.entries + a - 1) / a * a) + BATCH) * SECTION_STRIDE;
			ensureScratch(bytes);
			for (long p = (long) this.entries * SECTION_STRIDE; p < bytes; p += 4) {
				scratch.putInt((int) p, 0);
			}
			ringIndex = (ringIndex + 1) % RING;
			GpuBuffer buffer = buffers[ringIndex];
			if (buffer == null || buffer.isClosed() || buffer.size() < bytes) {
				if (buffer != null && !buffer.isClosed()) {
					buffer.close();
				}
				long cap = Math.max(bytes * 3 / 2, 64L * 1024L);
				buffer = RenderSystem.getDevice().createBuffer(() -> "Eagler terrain sections", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, cap);
				buffers[ringIndex] = buffer;
			}
			ByteBuffer view = scratch.duplicate().order(ByteOrder.LITTLE_ENDIAN);
			view.position(0).limit((int) bytes);
			RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, bytes), view);
			return buffer;
		}
	}

	private static void ensureScratch(final long bytes) {
		if (bytes > scratch.capacity()) {
			int cap = (int) Math.max(bytes, (long) scratch.capacity() * 2L);
			ByteBuffer n = ByteBuffer.allocateDirect(cap).order(ByteOrder.LITTLE_ENDIAN);
			ByteBuffer old = scratch.duplicate();
			old.position(0).limit(old.capacity());
			n.put(old);
			n.clear();
			scratch = n;
		}
	}

	/** One draw group (same vertex/index buffers) of one layer. */
	public static final class Group {
		public final int firstEntry;
		public final int[] counts;
		public final int[] firstIndices;
		public final int baseVertex;
		public final boolean uniformBaseVertex;

		public Group(final int firstEntry, final int[] counts, final int[] firstIndices, final int baseVertex, final boolean uniformBaseVertex) {
			this.firstEntry = firstEntry;
			this.counts = counts;
			this.firstIndices = firstIndices;
			this.baseVertex = baseVertex;
			this.uniformBaseVertex = uniformBaseVertex;
		}
	}

	public static GpuBufferSlice batchSlice(final GpuBuffer buffer, final int entry) {
		return buffer.slice((long) entry * SECTION_STRIDE, (long) BATCH * SECTION_STRIDE);
	}
}

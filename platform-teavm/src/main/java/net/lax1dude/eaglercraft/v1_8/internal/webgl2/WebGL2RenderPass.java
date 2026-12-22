/*
 * Copyright (c) 2026 lax1dude / Eagler 26.2. All Rights Reserved.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES.
 */
package net.lax1dude.eaglercraft.v1_8.internal.webgl2;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.util.ScissorState;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.lwjgl.PointerBuffer;

/** Eagler 26.4: WebGL2 render pass, ported from the 26.4 GlRenderPass. */
public class WebGL2RenderPass implements RenderPassBackend, net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.Backend {

	private final WebGL2CommandEncoder encoder;
	private final WebGL2Device device;
	private final ScissorState defaultScissorState;
	private final RenderPassLayout layout;
	private int currentSubpass = 0;

	protected WebGL2RenderPipeline pipeline;
	protected final GpuBufferSlice[] vertexBuffers = new GpuBufferSlice[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
	protected boolean vertexBufferDirty = true;
	protected GpuBuffer indexBuffer;
	protected IndexType indexType = IndexType.INT;
	private final ScissorState scissorState = new ScissorState();
	protected boolean scissorStateDirty = true;
	protected final List<Object> uniforms = new ArrayList<>();
	protected boolean[] dirtyUniforms = new boolean[0];
	protected boolean anyUniformDirty = false;
	protected boolean pipelineDirty = true;

	public WebGL2RenderPass(final WebGL2CommandEncoder encoder, final WebGL2Device device, final ScissorState defaultScissorState,
			final RenderPassLayout layout) {
		this.encoder = encoder;
		this.device = device;
		this.defaultScissorState = defaultScissorState;
		this.scissorState.setFrom(defaultScissorState);
		this.layout = layout;
	}

	@Override
	public void nextSubpass() {
		this.currentSubpass++;
		this.encoder.beginSubpass(this.layout, this.currentSubpass);
		this.pipelineDirty = true;
		this.scissorStateDirty = true;
	}

	@Override
	public void pushDebugGroup(final Supplier<String> label) {
	}

	@Override
	public void popDebugGroup() {
	}

	@Override
	public void setPipeline(final BackendRenderPipeline pipeline) {
		if (!(pipeline instanceof WebGL2RenderPipeline webglPipeline)) {
			throw new IllegalArgumentException("Pipeline must be instance of WebGL2RenderPipeline");
		}
		if (this.pipeline != webglPipeline) {
			int count = webglPipeline.program().maxUniformBinding() + 1;
			this.uniforms.clear();
			for (int i = 0; i < count; i++) {
				this.uniforms.add(null);
			}
			this.dirtyUniforms = new boolean[count];
			java.util.Arrays.fill(this.dirtyUniforms, true);
			this.anyUniformDirty = true;
			this.pipelineDirty = true;
		}
		this.pipeline = webglPipeline;
		this.vertexBufferDirty = true;
	}

	@Override
	public void setUniform(final int index, final Object value) {
		if (index < 0 || index >= this.uniforms.size()) {
			return;
		}
		this.uniforms.set(index, value);
		this.dirtyUniforms[index] = true;
		this.anyUniformDirty = true;
	}

	@Override
	public void pushConstants(final ByteBuffer value) {
		// No 26.4 vanilla shader declares push constants; WebGL2 has none.
	}

	@Override
	public void setViewport(final int x, final int y, final int width, final int height) {
		this.device.gl().viewport(x, y, width, height);
	}

	@Override
	public void enableScissor(final int x, final int y, final int width, final int height) {
		this.scissorState.enable(x, y, width, height);
		this.scissorStateDirty = true;
	}

	@Override
	public void disableScissor() {
		this.scissorState.setFrom(this.defaultScissorState);
		this.scissorStateDirty = true;
	}

	public boolean isScissorEnabled() {
		return this.scissorState.enabled();
	}

	public int getScissorX() {
		return this.scissorState.x();
	}

	public int getScissorY() {
		return this.scissorState.y();
	}

	public int getScissorWidth() {
		return this.scissorState.width();
	}

	public int getScissorHeight() {
		return this.scissorState.height();
	}

	@Override
	public void setVertexBuffer(final int slot, final GpuBufferSlice vertexBuffer) {
		this.vertexBuffers[slot] = vertexBuffer;
		this.vertexBufferDirty = true;
	}

	@Override
	public void setIndexBuffer(final GpuBuffer indexBuffer, final IndexType indexType) {
		this.indexBuffer = indexBuffer;
		this.indexType = indexType;
	}

	@Override
	public void drawIndexed(final int indexCount, final int instanceCount, final int firstIndex, final int vertexOffset, final int firstInstance) {
		this.encoder.executeDraw(this, vertexOffset, firstIndex, indexCount, this.indexType, instanceCount);
	}

	@Override
	public void multiDrawIndexed(final IntBuffer drawParameters, final int instanceCount, final int firstInstance, final int drawCount) {
		// interleaved {indexCount, firstIndex, vertexOffset} triples (feature disabled on WebGL2; emulated anyway)
		for (int i = 0; i < drawCount; i++) {
			int base = drawParameters.position() + i * 3;
			this.encoder.executeDraw(this, drawParameters.get(base + 2), drawParameters.get(base + 1), drawParameters.get(base), this.indexType,
					instanceCount);
		}
	}

	@Override
	public void multiDrawIndexed(final PointerBuffer firstIndexOffsets, final IntBuffer indexCounts, final IntBuffer vertexOffsets,
			final int drawCount) {
		int bytes = this.indexType.bytes;
		for (int i = 0; i < drawCount; i++) {
			int firstIndex = (int) (firstIndexOffsets.get(firstIndexOffsets.position() + i) / bytes);
			this.encoder.executeDraw(this, vertexOffsets.get(vertexOffsets.position() + i), firstIndex, indexCounts.get(indexCounts.position() + i),
					this.indexType, 1);
		}
	}

	@Override
	public void eaglerMultiDrawIndexed(final int[] counts, final int[] firstIndices, final int start, final int n, final int baseVertex) {
		this.encoder.eaglerExecuteMultiDraw(this, counts, firstIndices, start, n, baseVertex);
	}

	@Override
	public void drawIndexedIndirect(final GpuBufferSlice commands, final int drawCount) {
		throw new UnsupportedOperationException("WebGL2 does not support indirect draws");
	}

	@Override
	public void draw(final int vertexCount, final int instanceCount, final int firstVertex, final int firstInstance) {
		this.encoder.executeDraw(this, firstVertex, 0, vertexCount, null, instanceCount);
	}

	@Override
	public void multiDraw(final IntBuffer drawParameters, final int instanceCount, final int firstInstance, final int drawCount) {
		for (int i = 0; i < drawCount; i++) {
			int base = drawParameters.position() + i * 2;
			this.encoder.executeDraw(this, drawParameters.get(base + 1), 0, drawParameters.get(base), null, instanceCount);
		}
	}

	@Override
	public void multiDraw(final IntBuffer firstVertices, final IntBuffer vertexCounts, final int drawCount) {
		for (int i = 0; i < drawCount; i++) {
			this.encoder.executeDraw(this, firstVertices.get(firstVertices.position() + i), 0, vertexCounts.get(vertexCounts.position() + i), null, 1);
		}
	}

	@Override
	public void drawIndirect(final GpuBufferSlice commands, final int drawCount) {
		throw new UnsupportedOperationException("WebGL2 does not support indirect draws");
	}

	@Override
	public void writeTimestamp(final GpuQueryPool pool, final int index) {
		((WebGL2QueryPool) pool).writeTimestamp(index);
	}
}

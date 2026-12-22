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

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import java.util.List;
import org.teavm.jso.webgl.WebGLVertexArrayObject;

/**
 * Eagler 26.4: WebGL2 render pipeline. Holds the linked program, the pipeline's fixed-function
 * state (from CompiledRenderPipeline.CreateInfo) and a private VAO whose attribute pointers are
 * re-specified when the vertex buffers or the folded base vertex change.
 */
public final class WebGL2RenderPipeline implements BackendRenderPipeline {
	private final WebGL2Device device;
	private final WebGL2Program program;
	private final CompiledRenderPipeline.CreateInfo createInfo;
	private final WebGLVertexArrayObject vao;
	private final int[] slotStrides = new int[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
	private final int[] slotStepRates = new int[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
	private final GpuBufferSlice[] boundBuffers = new GpuBufferSlice[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
	private long boundBaseVertex = Long.MIN_VALUE;
	private boolean closed;
	final int primitiveMode;

	WebGL2RenderPipeline(final WebGL2Device device, final CompiledRenderPipeline.CreateInfo createInfo, final WebGL2Program program) {
		this.device = device;
		this.program = program;
		this.createInfo = createInfo;
		this.vao = device.gl().createVertexArray();
		if (this.vao == null) {
			throw new WebGL2ShaderException("Could not create vertex array for " + createInfo.name() + " (WebGL context lost?)");
		}
		for (CompiledRenderPipeline.CreateInfo.VertexBuffer vb : createInfo.vertexBuffers()) {
			this.slotStrides[vb.bufferSlot()] = vb.stride();
			this.slotStepRates[vb.bufferSlot()] = vb.stepRate();
		}
		this.primitiveMode = WebGL2Const.toGl(createInfo.primitiveTopology());
		WebGL2RenderingContextExt gl = device.gl();
		gl.bindVertexArray(this.vao);
		for (CompiledRenderPipeline.CreateInfo.AttribBinding attrib : createInfo.attribBindings()) {
			gl.enableVertexAttribArray(attrib.location());
			gl.vertexAttribDivisor(attrib.location(), this.slotStepRates[attrib.bufferSlot()]);
		}
		gl.bindVertexArray(null);
	}

	public WebGL2Program program() {
		return this.program;
	}

	public CompiledRenderPipeline.CreateInfo createInfo() {
		return this.createInfo;
	}

	/** Binds the VAO and re-points attributes if needed. Returns the VAO. */
	WebGLVertexArrayObject bindVertexArray(final GpuBufferSlice[] vertexBuffers, final long baseVertex, final boolean force) {
		return this.bindVertexArray(vertexBuffers, baseVertex, force, true);
	}

	/** bindVao=false when this pipeline's VAO is known to be bound already (skips a GL call per draw). */
	WebGLVertexArrayObject bindVertexArray(final GpuBufferSlice[] vertexBuffers, final long baseVertex, final boolean force,
			final boolean bindVao) {
		WebGL2RenderingContextExt gl = this.device.gl();
		if (bindVao) {
			gl.bindVertexArray(this.vao);
		}
		boolean changed = force || baseVertex != this.boundBaseVertex;
		if (!changed) {
			for (int i = 0; i < vertexBuffers.length; i++) {
				if (!sameSlice(vertexBuffers[i], this.boundBuffers[i])) {
					changed = true;
					break;
				}
			}
		}
		if (changed) {
			for (CompiledRenderPipeline.CreateInfo.AttribBinding attrib : this.createInfo.attribBindings()) {
				GpuBufferSlice slice = vertexBuffers[attrib.bufferSlot()];
				if (slice == null) {
					continue;
				}
				WebGL2Buffer buffer = (WebGL2Buffer) slice.buffer();
				gl.bindBuffer(WebGL2Const.GL_ARRAY_BUFFER, buffer.handle());
				int stride = this.slotStrides[attrib.bufferSlot()];
				long offset = slice.offset() + attrib.offset() + (this.slotStepRates[attrib.bufferSlot()] == 0 ? baseVertex * stride : 0L);
				int glExternalId = WebGL2Const.toGlExternalId(attrib.format());
				int glType = WebGL2Const.toGlType(attrib.format());
				int channels = WebGL2Const.glFormatChannelCount(glExternalId);
				if (WebGL2Const.isGlFormatInteger(glExternalId)) {
					gl.vertexAttribIPointer(attrib.location(), channels, glType, stride, (int) offset);
				} else {
					gl.vertexAttribPointer(attrib.location(), channels, glType, WebGL2Const.isFormatNormalized(attrib.format()), stride, (int) offset);
				}
			}
			System.arraycopy(vertexBuffers, 0, this.boundBuffers, 0, Math.min(vertexBuffers.length, this.boundBuffers.length));
			this.boundBaseVertex = baseVertex;
		}
		return this.vao;
	}

	private static boolean sameSlice(final GpuBufferSlice a, final GpuBufferSlice b) {
		if (a == b) {
			return true;
		}
		if (a == null || b == null) {
			return false;
		}
		return a.buffer() == b.buffer() && a.offset() == b.offset();
	}

	/** Applies depth/stencil/cull/blend/color-mask state. */
	void applyState() {
		WebGL2RenderingContextExt gl = this.device.gl();
		DepthStencilState ds = this.createInfo.depthStencilState();
		if (ds != null) {
			gl.enable(WebGL2Const.GL_DEPTH_TEST);
			gl.depthFunc(WebGL2Const.toGl(ds.depthTest()));
			gl.depthMask(ds.writeDepth());
			if (ds.depthBiasConstant() == 0.0F && ds.depthBiasScaleFactor() == 0.0F) {
				gl.disable(WebGL2Const.GL_POLYGON_OFFSET_FILL);
			} else {
				gl.polygonOffset(ds.depthBiasScaleFactor(), ds.depthBiasConstant());
				gl.enable(WebGL2Const.GL_POLYGON_OFFSET_FILL);
			}
			if (ds.stencilTest() != null) {
				gl.enable(WebGL2Const.GL_STENCIL_TEST);
				applyStencil(gl, 1028, ds.stencilTest().front());
				applyStencil(gl, 1029, ds.stencilTest().back());
			} else {
				gl.disable(WebGL2Const.GL_STENCIL_TEST);
			}
		} else {
			gl.disable(WebGL2Const.GL_DEPTH_TEST);
			gl.depthMask(false);
			gl.disable(WebGL2Const.GL_POLYGON_OFFSET_FILL);
			gl.disable(WebGL2Const.GL_STENCIL_TEST);
		}
		if (this.createInfo.cull()) {
			gl.enable(WebGL2Const.GL_CULL_FACE);
		} else {
			gl.disable(WebGL2Const.GL_CULL_FACE);
		}
		// WebGL2 has one global blend state and one color mask; use the first active target.
		List<ColorTargetState> targets = this.createInfo.colorTargetStates();
		ColorTargetState first = null;
		for (ColorTargetState state : targets) {
			if (state != null) {
				first = state;
				break;
			}
		}
		if (first != null) {
			if (first.blendFunction().isPresent()) {
				gl.enable(WebGL2Const.GL_BLEND);
				var bf = first.blendFunction().get();
				gl.blendFuncSeparate(WebGL2Const.toGl(bf.color().sourceFactor()), WebGL2Const.toGl(bf.color().destFactor()),
						WebGL2Const.toGl(bf.alpha().sourceFactor()), WebGL2Const.toGl(bf.alpha().destFactor()));
				gl.blendEquationSeparate(WebGL2Const.toGl(bf.color().op()), WebGL2Const.toGl(bf.alpha().op()));
			} else {
				gl.disable(WebGL2Const.GL_BLEND);
			}
			int mask = first.writeMask();
			gl.colorMask((mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0);
		} else {
			gl.disable(WebGL2Const.GL_BLEND);
			gl.colorMask(false, false, false, false);
		}
	}

	private static void applyStencil(final WebGL2RenderingContextExt gl, final int face,
			final com.mojang.renderpearl.api.pipeline.StencilTest.PerFace values) {
		gl.stencilFuncSeparate(face, WebGL2Const.toGl(values.compare()), values.reference(), values.compareMask());
		gl.stencilOpSeparate(face, WebGL2Const.toGl(values.fail()), WebGL2Const.toGl(values.depthFail()), WebGL2Const.toGl(values.pass()));
		gl.stencilMaskSeparate(face, values.writeMask());
	}

	@Override
	public boolean isClosed() {
		return this.closed;
	}

	@Override
	public void close() {
		if (!this.closed) {
			this.closed = true;
			this.program.close();
			this.device.gl().deleteVertexArray(this.vao);
			this.device.invalidateCachedBindings();
		}
	}
}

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

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.util.ScissorState;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.buffers.TransientMemory;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.joml.Vector4fc;
import org.teavm.jso.typedarrays.Int8Array;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.webgl.WebGLFramebuffer;
import org.teavm.jso.webgl.WebGLProgram;
import org.teavm.jso.webgl.WebGLShader;
import org.teavm.jso.webgl.WebGLUniformLocation;
import org.teavm.jso.webgl.WebGLVertexArrayObject;

/**
 * Phase 3.3a WebGL2 CommandEncoderBackend — the bulk of the backend, ported from
 * com.mojang.renderpearl.backend.opengl.GlCommandEncoder. Structural changes vs GL (recon):
 *  - submit() is NON-BLOCKING (recon §5): GlCommandEncoder.submit() blocks on the
 *    2-frames-ago fence via clientWaitSync(MAX), which would freeze the browser.
 *    Browser/compositor submission already provides back-pressure at the rAF
 *    boundary, so per-frame pacing fences are unnecessary here.
 *  - DirectStateAccess/FrameBufferCache collapse into two scratch FBOs bound
 *    directly (no DSA on WebGL2).
 *  - Indexed baseVertex is folded into vertex-attribute offsets (WebGL2VertexArray).
 *  - glDrawBuffer(single) → drawBuffers([...]) (recon §3).
 *  - glPolygonMode / wireframe: no-op. multiDraw and indirect: UnsupportedOperation.
 */
public class WebGL2CommandEncoder implements CommandEncoderBackend, AutoCloseable {

	private final WebGL2Device device;
	private final WebGL2RenderingContextExt gl;
	private WebGL2TransientMemory transientMemory;
	private final WebGLFramebuffer readFbo;
	private final WebGLFramebuffer drawFbo;

	private WebGL2RenderPipeline lastPipeline;
	private Object lastProgram;
	private Object lastVertexArray;
	private int lastDrawBufferCount = -1;
	private final List<WebGL2TextureView> renderPassAttachments = new ArrayList<>();
	private int boundColorCount = 0;
	private boolean boundDepthStencil = false;

	protected WebGL2CommandEncoder(final WebGL2Device device) {
		this.device = device;
		this.gl = device.gl();
		this.readFbo = this.gl.createFramebuffer();
		this.drawFbo = this.gl.createFramebuffer();
		WebGL2Texture.eaglerOnDelete = this::eaglerPurgeFbos;
	}

	WebGL2Device device() {
		return this.device;
	}

	/**
	 * Forget the cached program / VAO / pipeline-state bindings. Must be called after any GL call
	 * outside the draw path changes them (pipeline creation binds a null VAO and program, closing a
	 * pipeline deletes its VAO). Skipping a rebind against a stale cache draws with no VAO or the
	 * wrong program: invisible entities (MC-313891) and flickering geometry (MC-313926).
	 */
	void invalidateCachedBindings() {
		this.lastProgram = null;
		this.lastVertexArray = null;
		this.lastPipeline = null;
	}

	/** True when the texel-buffer emulation texture for this slice no longer matches the buffer. */
	private static boolean texelBufferStale(final GpuBufferSlice slice) {
		if (!(slice.buffer() instanceof WebGL2Buffer buffer) || !(buffer.eaglerTexelCache instanceof TexelCache cache)) {
			return true;
		}
		return cache.texture == null || cache.version != buffer.eaglerVersion || cache.offset != slice.offset()
				|| cache.length != slice.length();
	}

	WebGL2RenderingContextExt gl() {
		return this.gl;
	}

	private static Int8Array asInt8(final ByteBuffer data) {
		return Int8Array.fromJavaBuffer(data);
	}

	/**
	 * WebGL2 requires the pixel view for an UNSIGNED_BYTE (5121) tex(Sub)Image2D
	 * upload to be a Uint8Array/Uint8ClampedArray; a signed Int8Array is rejected
	 * with INVALID_OPERATION (1282). Reinterpret the same bytes as unsigned (a
	 * zero-copy view over the identical ArrayBuffer range), mirroring
	 * TeaVMUtils.unwrapUnsignedByteArray.
	 */
	private static Uint8Array asUint8(final ByteBuffer data) {
		Int8Array i8 = Int8Array.fromJavaBuffer(data);
		return Uint8Array.create(i8.getBuffer(), i8.getByteOffset(), i8.getLength());
	}

	/** Phase 3.3b title probe: running draw-call counter (drawFromBuffers). */
	private long drawCallsTotal;

	public long getDrawCallsTotal() {
		return this.drawCallsTotal;
	}

	@Override
	public void submit() {
		// The canvas is submitted asynchronously and WebGL defers deletion of buffers
		// referenced by queued commands. One rAF in WebGL2Surface.present() is the only
		// frame boundary needed; extra submit fences caused multi-frame stalls.
		if (this.transientMemory != null) {
			this.transientMemory.rotate();
		}
	}

	@Override
	public TransientMemory transientMemory() {
		if (this.transientMemory == null) {
			this.transientMemory = new WebGL2TransientMemory(this.gl);
		}
		return this.transientMemory;
	}

	private void bindColorDepthFbo(final WebGLFramebuffer fbo, final int target, final List<WebGL2Texture> colors, final WebGL2Texture depth,
			final int depthMipLevel) {
		this.bindColorDepthFbo(fbo, target, colors, 0, depth, depthMipLevel);
	}

	// Eagler FBO pool: one framebuffer object per distinct attachment set, so render passes just
	// bind a ready framebuffer instead of re-attaching textures (dozens of framebufferTexture2D
	// calls and a completeness re-validation in ANGLE every frame).
	private record EaglerFboKey(List<WebGL2Texture> colors, int colorMip, WebGL2Texture depth, int depthMip) {
		boolean uses(final WebGL2Texture t) {
			return this.depth == t || this.colors.contains(t);
		}
	}

	private final java.util.HashMap<EaglerFboKey, WebGLFramebuffer> eaglerFboPool = new java.util.HashMap<>();

	private void eaglerPurgeFbos(final WebGL2Texture t) {
		final java.util.Iterator<java.util.Map.Entry<EaglerFboKey, WebGLFramebuffer>> it = this.eaglerFboPool.entrySet().iterator();
		while (it.hasNext()) {
			final java.util.Map.Entry<EaglerFboKey, WebGLFramebuffer> e = it.next();
			if (e.getKey().uses(t)) {
				this.gl.deleteFramebuffer(e.getValue());
				it.remove();
			}
		}
	}

	private void bindColorDepthFbo(final WebGLFramebuffer fbo, final int target, final List<WebGL2Texture> colors, final int colorMipLevel,
			final WebGL2Texture depth, final int depthMipLevel) {
		this.lastDrawBufferCount = -1;
		final EaglerFboKey key = new EaglerFboKey(List.copyOf(colors), colorMipLevel, depth, depthMipLevel);
		final WebGLFramebuffer pooled = this.eaglerFboPool.get(key);
		if (pooled != null) {
			this.gl.bindFramebuffer(target, pooled);
			return;
		}
		if (this.eaglerFboPool.size() >= 128) {
			for (WebGLFramebuffer old : this.eaglerFboPool.values()) {
				this.gl.deleteFramebuffer(old);
			}
			this.eaglerFboPool.clear();
		}
		final WebGLFramebuffer created = this.gl.createFramebuffer();
		this.eaglerFboPool.put(key, created);
		this.gl.bindFramebuffer(target, created);
		for (int i = 0; i < colors.size(); i++) {
			this.gl.framebufferTexture2D(target, WebGL2Const.GL_COLOR_ATTACHMENT0 + i, WebGL2Const.GL_TEXTURE_2D, colors.get(i).id, colorMipLevel);
		}
		if (depth != null) {
			this.gl.framebufferTexture2D(target,
					depth.getFormat().hasStencilAspect() ? WebGL2Const.GL_DEPTH_STENCIL_ATTACHMENT : WebGL2Const.GL_DEPTH_ATTACHMENT,
					WebGL2Const.GL_TEXTURE_2D, depth.id, depthMipLevel);
		}
	}

	@SuppressWarnings("unused")
	private void eaglerBindColorDepthFboLegacy(final WebGLFramebuffer fbo, final int target, final List<WebGL2Texture> colors, final int colorMipLevel,
			final WebGL2Texture depth, final int depthMipLevel) {
		this.lastDrawBufferCount = -1;
		this.gl.bindFramebuffer(target, fbo);
		int n = Math.max(colors.size(), fbo == this.drawFbo ? this.boundColorCount : 8);
		for (int i = 0; i < n; i++) {
			WebGL2Texture c = i < colors.size() ? colors.get(i) : null;
			this.gl.framebufferTexture2D(target, WebGL2Const.GL_COLOR_ATTACHMENT0 + i, WebGL2Const.GL_TEXTURE_2D, c == null ? null : c.id,
					colorMipLevel);
		}
		if (fbo == this.drawFbo) {
			this.boundColorCount = colors.size();
		}
		boolean stencil = depth != null && depth.getFormat().hasStencilAspect();
		if (stencil) {
			this.gl.framebufferTexture2D(target, WebGL2Const.GL_DEPTH_STENCIL_ATTACHMENT, WebGL2Const.GL_TEXTURE_2D, depth.id, depthMipLevel);
		} else {
			// clearing DEPTH_STENCIL detaches both points
			this.gl.framebufferTexture2D(target, WebGL2Const.GL_DEPTH_STENCIL_ATTACHMENT, WebGL2Const.GL_TEXTURE_2D, null, 0);
			this.gl.framebufferTexture2D(target, WebGL2Const.GL_DEPTH_ATTACHMENT, WebGL2Const.GL_TEXTURE_2D, depth == null ? null : depth.id,
					depthMipLevel);
		}
	}

	@Override
	public RenderPassBackend createRenderPass(final RenderPassDescriptor descriptor) {
		this.gl.depthMask(true);
		this.gl.colorMask(true, true, true, true);
		this.gl.stencilMask(-1);
		RenderPassDescriptor.Attachment firstAttachment = descriptor.attachments().getFirst();
		int width = firstAttachment.textureView().getWidth(0);
		int height = firstAttachment.textureView().getHeight(0);
		this.gl.viewport(0, 0, width, height);
		RenderPass.RenderArea renderArea = descriptor.renderArea();
		this.gl.enable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.scissor(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
		this.renderPassAttachments.clear();
		for (RenderPassDescriptor.Attachment attachment : descriptor.attachments()) {
			WebGL2TextureView view = (WebGL2TextureView) attachment.textureView();
			this.renderPassAttachments.add(view);
			RenderPassDescriptor.Attachment.ClearValue clear = attachment.clearValue();
			if (clear != null) {
				GpuFormat format = view.texture().getFormat();
				if (format.hasColorAspect()) {
					this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, List.of(view.texture()), view.baseMipLevel(), null, 0);
					this.gl.drawBuffers(new int[] { WebGL2Const.GL_COLOR_ATTACHMENT0 });
					Vector4fc c = clear.color();
					this.gl.clearColor(c.x(), c.y(), c.z(), c.w());
					this.gl.clear(WebGL2Const.GL_COLOR_BUFFER_BIT);
				} else {
					this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, List.of(), 0, view.texture(), view.baseMipLevel());
					this.gl.drawBuffers(new int[] { 0 });
					int bits = 0;
					if (format.hasDepthAspect()) {
						this.gl.clearDepth(clear.depth());
						bits |= WebGL2Const.GL_DEPTH_BUFFER_BIT;
					}
					if (format.hasStencilAspect()) {
						this.gl.clearStencil(clear.stencil());
						bits |= WebGL2Const.GL_STENCIL_BUFFER_BIT;
					}
					if (bits != 0) {
						this.gl.clear(bits);
					}
				}
			}
		}
		this.beginSubpass(descriptor.layout(), 0);
		ScissorState scissorState = new ScissorState();
		scissorState.enable(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
		return new WebGL2RenderPass(this, this.device, scissorState, descriptor.layout());
	}

	/** Currently bound subpass attachments, used to avoid sampling a texture we are rendering into. */
	private final List<WebGL2Texture> subpassTargets = new ArrayList<>();

	void beginSubpass(final RenderPassLayout layout, final int subpassIndex) {
		RenderPassLayout.Subpass subpass = layout.subpass(subpassIndex);
		int count = subpass.colorAttachments().size();
		int[] drawBuffers = new int[count];
		List<WebGL2Texture> colors = new ArrayList<>(count);
		int colorMip = 0;
		this.subpassTargets.clear();
		for (int i = 0; i < count; i++) {
			int attachment = subpass.colorAttachments().getByte(i);
			if (attachment != -1) {
				WebGL2TextureView view = this.renderPassAttachments.get(attachment);
				colors.add(view.texture());
				colorMip = view.baseMipLevel();
				drawBuffers[i] = WebGL2Const.GL_COLOR_ATTACHMENT0 + i;
				this.subpassTargets.add(view.texture());
			} else {
				colors.add(null);
				drawBuffers[i] = 0;
			}
		}
		WebGL2Texture depth = null;
		int depthMip = 0;
		if (subpass.depthStencilAttachment() != -1) {
			WebGL2TextureView view = this.renderPassAttachments.get(subpass.depthStencilAttachment());
			depth = view.texture();
			depthMip = view.baseMipLevel();
			this.subpassTargets.add(depth);
		}
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, colors, colorMip, depth, depthMip);
		this.gl.drawBuffers(drawBuffers);
		this.lastDrawBufferCount = count;
		this.lastPipeline = null;
	}

	@Override
	public void submitRenderPass() {
		this.lastDrawBufferCount = -1;
		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
	}

	@Override
	public void clearStencilTexture(final GpuTexture stencilTexture, final byte clearStencil) {
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, new ArrayList<>(), (WebGL2Texture) stencilTexture, 0);
		this.gl.drawBuffers(new int[] { 0 });
		this.gl.stencilMask(-1);
		this.gl.clearStencil(clearStencil);
		this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.clear(WebGL2Const.GL_STENCIL_BUFFER_BIT);
		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
	}

	@Override
	public void clearColorTexture(final GpuTexture colorTexture, final Vector4fc clearColor) {
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, List.of((WebGL2Texture) colorTexture), null, 0);
		this.gl.clearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
		this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.colorMask(true, true, true, true);
		this.gl.clear(WebGL2Const.GL_COLOR_BUFFER_BIT);
		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
	}

	@Override
	public void clearColorAndDepthTextures(final GpuTexture colorTexture, final Vector4fc clearColor, final GpuTexture depthTexture, final double clearDepth) {
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, List.of((WebGL2Texture) colorTexture), (WebGL2Texture) depthTexture, 0);
		this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.clearDepth((float) clearDepth);
		this.gl.clearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
		this.gl.depthMask(true);
		this.gl.colorMask(true, true, true, true);
		this.gl.clear(WebGL2Const.GL_COLOR_BUFFER_BIT | WebGL2Const.GL_DEPTH_BUFFER_BIT);
		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
	}

	@Override
	public void clearDepthTexture(final GpuTexture depthTexture, final double clearDepth) {
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_FRAMEBUFFER, new ArrayList<>(), (WebGL2Texture) depthTexture, 0);
		this.gl.drawBuffers(new int[] { 0 });
		this.gl.clearDepth((float) clearDepth);
		this.gl.depthMask(true);
		this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.clear(WebGL2Const.GL_DEPTH_BUFFER_BIT);
		this.gl.drawBuffers(new int[] { WebGL2Const.GL_COLOR_ATTACHMENT0 });
		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
	}

	@Override
	public void writeToBuffer(final GpuBufferSlice slice, final ByteBuffer data) {
		WebGL2Buffer buffer = (WebGL2Buffer) slice.buffer();
		buffer.checkCanBeUsed();
		this.gl.bindBuffer(buffer.target(), buffer.handle());
		final org.teavm.jso.typedarrays.Int8Array eaglerData = asInt8(data);
		this.gl.bufferSubData(buffer.target(), (int) slice.offset(), eaglerData);
		buffer.markWrittenCpu(slice.offset(), eaglerData);
		this.gl.bindBuffer(buffer.target(), null);
	}

	@Override
	public void copyToBuffer(final GpuBufferSlice source, final GpuBufferSlice target) {
		WebGL2Buffer src = (WebGL2Buffer) source.buffer();
		WebGL2Buffer dst = (WebGL2Buffer) target.buffer();
		src.checkCanBeUsed();
		dst.checkCanBeUsed();
		// THE menu/skin black-render bug (real GPU only): WebGL2 (spec 3.7.3, enforced by
		// ANGLE but IGNORED by headless SwiftShader) raises GL_INVALID_OPERATION on
		// copyBufferSubData when exactly one endpoint is an ELEMENT_ARRAY_BUFFER. MC's
		// StagedVertexBuffer copies its index slice from a NON-element staging buffer into
		// an ELEMENT (index) GPU buffer in one copyToBuffer — so on real hardware the index
		// buffer silently stayed empty and every indexed draw (panorama cubemap = gray menu,
		// GUI skin/entity picture-in-picture = black box, textured menu-background quads =
		// black) drew nothing. When the element/non-element categories differ, round-trip
		// through CPU via each buffer's own native bind target (no single call ever mixes
		// the two categories). Index slices here are small (GUI/PiP/panorama meshes).
		final boolean srcElem = src.target() == WebGL2Const.GL_ELEMENT_ARRAY_BUFFER;
		final boolean dstElem = dst.target() == WebGL2Const.GL_ELEMENT_ARRAY_BUFFER;
		if (srcElem != dstElem) {
			final int len = (int) source.length();
			// Eagler: read from the source's CPU mirror (one readback the first time, then none).
			final org.teavm.jso.typedarrays.Int8Array view = src.eaglerReadContents(source.offset(), len);
			this.gl.bindBuffer(dst.target(), dst.handle());
			this.gl.bufferSubData(dst.target(), (int) target.offset(), view);
			dst.markWrittenCpu(target.offset(), view);
			this.gl.bindBuffer(dst.target(), null);
			return;
		}
		this.gl.bindBuffer(WebGL2Const.GL_COPY_READ_BUFFER, src.handle());
		this.gl.bindBuffer(WebGL2Const.GL_COPY_WRITE_BUFFER, dst.handle());
		this.gl.copyBufferSubData(WebGL2Const.GL_COPY_READ_BUFFER, WebGL2Const.GL_COPY_WRITE_BUFFER, (int) source.offset(), (int) target.offset(),
				(int) source.length());
		dst.markWritten(target.offset(), source.length());
		this.gl.bindBuffer(WebGL2Const.GL_COPY_READ_BUFFER, null);
		this.gl.bindBuffer(WebGL2Const.GL_COPY_WRITE_BUFFER, null);
	}

	@Override
	public void writeToTexture(final GpuTexture destination, final ByteBuffer source, final int mipLevel, final int depthOrLayer, final int destX,
			final int destY, final int width, final int height) {
		WebGL2Texture tex = (WebGL2Texture) destination;
		int target;
		if (tex.cubemap) {
			target = WebGL2Const.CUBEMAP_TARGETS[depthOrLayer % 6];
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_CUBE_MAP, tex.id);
		} else {
			target = WebGL2Const.GL_TEXTURE_2D;
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_2D, tex.id);
		}
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ROW_LENGTH, width);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_PIXELS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_ROWS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ALIGNMENT, destination.getFormat().componentCount());
		this.gl.texSubImage2D(target, mipLevel, destX, destY, width, height, WebGL2Const.toGlExternalId(destination.getFormat()), 5121, asUint8(source));
	}

	@Override
	public void copyBufferToTexture(final GpuBufferSlice source, final int sourceX, final int sourceY, final int sourceWidth, final int sourceHeight,
			final GpuTexture destination, final int destinationX, final int destinationY, final int copyWidth, final int copyHeight, final int mipLevel,
			final int arrayLayer) {
		WebGL2Texture tex = (WebGL2Texture) destination;
		int target;
		if (tex.cubemap) {
			target = WebGL2Const.CUBEMAP_TARGETS[arrayLayer % 6];
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_CUBE_MAP, tex.id);
		} else {
			target = WebGL2Const.GL_TEXTURE_2D;
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_2D, tex.id);
		}
		int texelSize = destination.getFormat().blockSize();
		long skipBytes = (sourceX + (long) sourceY * sourceWidth) * texelSize;
		WebGL2Buffer srcBuf = (WebGL2Buffer) source.buffer();
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_UNPACK_BUFFER, srcBuf.handle());
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ROW_LENGTH, sourceWidth);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_IMAGE_HEIGHT, sourceHeight);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_PIXELS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_ROWS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ALIGNMENT, destination.getFormat().byteAlignment());
		this.gl.texSubImage2D(target, mipLevel, destinationX, destinationY, copyWidth, copyHeight,
				WebGL2Const.toGlExternalId(destination.getFormat()), WebGL2Const.toGlType(destination.getFormat()), (int) (source.offset() + skipBytes));
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_UNPACK_BUFFER, null);
	}

	@Override
	public void copyTextureToBuffer(final GpuTexture source, final GpuBuffer destination, final long offset, final int mipLevel, final int x,
			final int y, final int width, final int height) {
		WebGL2Buffer dst = (WebGL2Buffer) destination;
		dst.checkCanBeUsed();
		boolean depth = source.getFormat().hasDepthAspect();
		this.bindColorDepthFbo(this.readFbo, WebGL2Const.GL_READ_FRAMEBUFFER, depth ? List.of() : List.of((WebGL2Texture) source), mipLevel,
				depth ? (WebGL2Texture) source : null, mipLevel);
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_PACK_BUFFER, dst.handle());
		this.gl.pixelStorei(WebGL2Const.GL_PACK_ROW_LENGTH, width);
		this.gl.readPixels(x, y, width, height, WebGL2Const.toGlExternalId(source.getFormat()), WebGL2Const.toGlType(source.getFormat()), (int) offset);
		dst.markWritten(0L, dst.size());
		this.gl.pixelStorei(WebGL2Const.GL_PACK_ROW_LENGTH, 0);
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_PACK_BUFFER, null);
		this.gl.bindFramebuffer(WebGL2Const.GL_READ_FRAMEBUFFER, null);
	}

	@Override
	public void copyTextureToTexture(final GpuTexture source, final GpuTexture destination, final int mipLevel, final int destX, final int destY,
			final int sourceX, final int sourceY, final int width, final int height) {
		boolean isDepth = source.getFormat().hasDepthAspect();
		WebGL2Texture src = (WebGL2Texture) source;
		WebGL2Texture dst = (WebGL2Texture) destination;
		this.bindColorDepthFbo(this.readFbo, WebGL2Const.GL_READ_FRAMEBUFFER, isDepth ? new ArrayList<>() : List.of(src), isDepth ? src : null, 0);
		this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_DRAW_FRAMEBUFFER, isDepth ? new ArrayList<>() : List.of(dst), isDepth ? dst : null, 0);
		int mask = isDepth ? WebGL2Const.GL_DEPTH_BUFFER_BIT : WebGL2Const.GL_COLOR_BUFFER_BIT;
		this.gl.blitFramebuffer(sourceX, sourceY, sourceX + width, sourceY + height, destX, destY, destX + width, destY + height, mask, WebGL2Const.GL_NEAREST);
		this.gl.bindFramebuffer(WebGL2Const.GL_READ_FRAMEBUFFER, null);
		this.gl.bindFramebuffer(WebGL2Const.GL_DRAW_FRAMEBUFFER, null);
	}

	// Present pipeline (built once, shared across the per-frame command encoders —
	// there is exactly one WebGL2 context per client). Upstream
	// GlCommandEncoder.presentTexture blits the offscreen color target into the
	// default framebuffer with glBlitFramebuffer. That silently NO-OPS on
	// ANGLE/SwiftShader when the DRAW target is the default framebuffer (nothing is
	// written to the canvas, and getError() stays 0), which is why the canvas was
	// black despite a colored source and no GL error. We present instead with a
	// fullscreen-triangle draw that samples the color target — an ordinary
	// fragment-pipeline write that reliably lands on fbo 0 (the same approach as
	// EaglercraftGPU's screen copy).
	private static WebGLProgram presentProgram;
	private static WebGLUniformLocation presentTexLoc;
	private static WebGLVertexArrayObject presentVao;
	private static boolean presentPipelineFailed;

	private void ensurePresentPipeline() {
		if (presentProgram != null || presentPipelineFailed) {
			return;
		}
		// gl_VertexID fullscreen triangle: ids 0,1,2 -> clip (-1,-1),(3,-1),(-1,3);
		// v_uv 0..1 across the visible area, origin bottom-left (matches the GL blit
		// orientation, so no vertical flip vs the upstream present).
		final String vsh = "#version 300 es\n"
				+ "precision highp float;\n"
				+ "out vec2 v_uv;\n"
				+ "void main() {\n"
				+ "  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));\n"
				+ "  v_uv = p;\n"
				+ "  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);\n"
				+ "}\n";
		final String fsh = "#version 300 es\n"
				+ "precision highp float;\n"
				+ "uniform sampler2D u_tex;\n"
				+ "in vec2 v_uv;\n"
				+ "out vec4 fragColor;\n"
				+ "void main() {\n"
				+ "  fragColor = texture(u_tex, v_uv);\n"
				+ "}\n";
		WebGLShader vs = this.gl.createShader(WebGL2Const.GL_VERTEX_SHADER);
		this.gl.shaderSource(vs, vsh);
		this.gl.compileShader(vs);
		if (!this.gl.getShaderParameterb(vs, WebGL2Const.GL_COMPILE_STATUS)) {
			System.err.println("eagler-present: present VS compile failed: " + this.gl.getShaderInfoLog(vs));
			this.gl.deleteShader(vs);
			presentPipelineFailed = true;
			return;
		}
		WebGLShader fs = this.gl.createShader(WebGL2Const.GL_FRAGMENT_SHADER);
		this.gl.shaderSource(fs, fsh);
		this.gl.compileShader(fs);
		if (!this.gl.getShaderParameterb(fs, WebGL2Const.GL_COMPILE_STATUS)) {
			System.err.println("eagler-present: present FS compile failed: " + this.gl.getShaderInfoLog(fs));
			this.gl.deleteShader(vs);
			this.gl.deleteShader(fs);
			presentPipelineFailed = true;
			return;
		}
		WebGLProgram prog = this.gl.createProgram();
		this.gl.attachShader(prog, vs);
		this.gl.attachShader(prog, fs);
		this.gl.linkProgram(prog);
		if (!this.gl.getProgramParameterb(prog, WebGL2Const.GL_LINK_STATUS)) {
			System.err.println("eagler-present: present program link failed: " + this.gl.getProgramInfoLog(prog));
			this.gl.deleteProgram(prog);
			this.gl.deleteShader(vs);
			this.gl.deleteShader(fs);
			presentPipelineFailed = true;
			return;
		}
		this.gl.deleteShader(vs);
		this.gl.deleteShader(fs);
		presentTexLoc = this.gl.getUniformLocation(prog, "u_tex");
		presentVao = this.gl.createVertexArray();
		presentProgram = prog;
		System.err.println("eagler-present: fullscreen-quad present pipeline ready");
	}

	/** Phase 3.3b present diagnostic: log the first few presents (source + canvas
	 *  center pixels) to confirm the quad lands on fbo 0. Remove once verified. */
	private static int presentDiagCount = 0;

	public void presentTexture(final GpuTextureView textureView, final int swapchainWidth, final int swapchainHeight) {
		int copyWidth = Math.min(swapchainWidth, textureView.getWidth(0));
		int copyHeight = Math.min(swapchainHeight, textureView.getHeight(0));
		this.ensurePresentPipeline();
		WebGL2Texture srcTex = ((WebGL2TextureView) textureView).texture();

		this.gl.bindFramebuffer(WebGL2Const.GL_FRAMEBUFFER, null);
		this.gl.viewport(0, 0, swapchainWidth, swapchainHeight);
		this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
		this.gl.disable(WebGL2Const.GL_DEPTH_TEST);
		this.gl.disable(WebGL2Const.GL_BLEND);
		this.gl.disable(WebGL2Const.GL_CULL_FACE);
		this.gl.disable(WebGL2Const.GL_STENCIL_TEST);
		this.gl.depthMask(true);
		this.gl.colorMask(true, true, true, true);

		if (presentProgram != null) {
			this.gl.useProgram(presentProgram);
			this.gl.activeTexture(WebGL2Const.GL_TEXTURE0);
			// unbind any sampler object so the texture's own params govern the fetch
			this.gl.bindSampler(0, null);
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_2D, srcTex.id);
			// the color target's default min filter is NEAREST_MIPMAP_LINEAR, which is
			// sampling-INCOMPLETE with a single mip level (would fetch black). Force a
			// clamped nearest fetch so the present is always complete.
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_MIN_FILTER, WebGL2Const.GL_NEAREST);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_MAG_FILTER, WebGL2Const.GL_NEAREST);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_WRAP_S, WebGL2Const.GL_CLAMP_TO_EDGE);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_WRAP_T, WebGL2Const.GL_CLAMP_TO_EDGE);
			this.gl.uniform1i(presentTexLoc, 0);
			this.gl.bindVertexArray(presentVao);
			this.gl.drawArrays(WebGL2Const.GL_TRIANGLES, 0, 3);
			this.gl.bindVertexArray(null);
			// present just bound presentProgram + presentVao via untracked GL calls. Invalidate the
			// encoder's cached program/VAO so the next pass's first draw re-binds its own program.
			// Otherwise trySetup() skips useProgram (sees no program change) yet still fires
			// uniform1i(sampler.location(),…) under presentProgram -> "location is not from the
			// associated program", and the sampler keeps a stale texture unit -> corrupt atlas/textures.
			// Both the Wasm-GC and JavaScript targets share this GL state, so both caches
			// must be invalidated before bindVertexArray can safely skip identical binds.
			this.lastProgram = null;
			this.lastVertexArray = null;
		}

		if (WebGL2Surface.titleProbeEnabled && presentDiagCount < 3 && copyWidth > 4 && copyHeight > 4) {
			int errAfter = this.gl.getError();
			Uint8Array fbo0 = Uint8Array.create(4);
			this.gl.bindFramebuffer(WebGL2Const.GL_READ_FRAMEBUFFER, null);
			this.gl.readPixels(swapchainWidth / 2, swapchainHeight / 2, 1, 1, 6408 /*RGBA*/, 5121 /*UBYTE*/, fbo0);
			Uint8Array srcMid = Uint8Array.create(4);
			this.bindColorDepthFbo(this.drawFbo, WebGL2Const.GL_READ_FRAMEBUFFER, List.of(srcTex), null, 0);
			this.gl.readPixels(copyWidth / 2, copyHeight / 2, 1, 1, 6408, 5121, srcMid);
			this.gl.bindFramebuffer(WebGL2Const.GL_READ_FRAMEBUFFER, null);
			System.err.println("eagler-present-diag#" + presentDiagCount + ": quad swap=" + swapchainWidth + "x" + swapchainHeight
					+ " tex=" + textureView.getWidth(0) + "x" + textureView.getHeight(0)
					+ " SRC_center=" + srcMid.get(0) + "," + srcMid.get(1) + "," + srcMid.get(2)
					+ " FBO0_center=" + fbo0.get(0) + "," + fbo0.get(1) + "," + fbo0.get(2)
					+ " progReady=" + (presentProgram != null) + " glErr=" + errAfter);
			presentDiagCount++;
		}
	}

	@Override
	public GpuFence createFence() {
		// Eagler: every WebGL upload (bufferSubData/texSubImage) copies the caller's bytes and
		// every readback (getBufferSubData) is synchronous, so the CPU never races the GPU here.
		// Real fenceSyncs only made MappableRingBuffer.currentBuffer() yield-wait for the GPU
		// (several times a frame), serializing CPU and GPU and capping the frame rate.
		return EAGLER_SIGNALED_FENCE;
	}

	private static final GpuFence EAGLER_SIGNALED_FENCE = new GpuFence() {
		@Override
		public void close() {
		}

		@Override
		public boolean awaitCompletion(final long timeoutNS) {
			return true;
		}
	};

	@Override
	public void writeTimestamp(final GpuQueryPool pool, final int index) {
		((WebGL2QueryPool) pool).writeTimestamp(index);
	}

	// ==== draw path ====

	protected void executeDraw(final WebGL2RenderPass renderPass, final int baseVertex, final int firstIndex, final int drawCount,
			final IndexType indexType, final int instanceCount) {
		if (!this.setupDraw(renderPass, indexType != null ? baseVertex : 0)) {
			return;
		}
		++this.drawCallsTotal;
		int mode = renderPass.pipeline.primitiveMode;
		if (indexType != null) {
			// baseVertex is folded into the VAO attribute offsets (WebGL2 has no drawElementsBaseVertex).
			this.gl.bindBuffer(WebGL2Const.GL_ELEMENT_ARRAY_BUFFER, ((WebGL2Buffer) renderPass.indexBuffer).handle());
			this.gl.drawElementsInstanced(mode, drawCount, WebGL2Const.toGl(indexType), firstIndex * indexType.bytes, instanceCount);
		} else {
			// first vertex stays in gl_VertexID (several shaders decode it)
			this.gl.drawArraysInstanced(mode, baseVertex, drawCount, instanceCount);
		}
	}

	private org.teavm.jso.typedarrays.Int32Array eaglerMdCounts = org.teavm.jso.typedarrays.Int32Array.create(256);
	private org.teavm.jso.typedarrays.Int32Array eaglerMdOffsets = org.teavm.jso.typedarrays.Int32Array.create(256);

	/** Eagler: one multiDrawElementsWEBGL for n terrain sections; falls back to single draws. */
	protected void eaglerExecuteMultiDraw(final WebGL2RenderPass renderPass, final int[] counts, final int[] firstIndices, final int start, final int n,
			final int baseVertex) {
		if (n <= 0 || renderPass.indexBuffer == null) {
			return;
		}
		final org.teavm.jso.JSObject ext = WebGL2Device.eaglerMultiDrawExt;
		if (ext == null) {
			for (int i = 0; i < n; i++) {
				this.executeDraw(renderPass, baseVertex, firstIndices[start + i], counts[start + i], renderPass.indexType, 1);
			}
			return;
		}
		if (!this.setupDraw(renderPass, baseVertex)) {
			return;
		}
		this.drawCallsTotal += n;
		if (this.eaglerMdCounts.getLength() < n) {
			this.eaglerMdCounts = org.teavm.jso.typedarrays.Int32Array.create(n);
			this.eaglerMdOffsets = org.teavm.jso.typedarrays.Int32Array.create(n);
		}
		final int bytes = renderPass.indexType.bytes;
		eaglerFillDrawArrays(this.eaglerMdCounts, this.eaglerMdOffsets, counts, firstIndices, start, n, bytes);
		this.gl.bindBuffer(WebGL2Const.GL_ELEMENT_ARRAY_BUFFER, ((WebGL2Buffer) renderPass.indexBuffer).handle());
		eaglerMultiDrawElements(ext, renderPass.pipeline.primitiveMode, this.eaglerMdCounts, WebGL2Const.toGl(renderPass.indexType), this.eaglerMdOffsets, n);
	}

	private static void eaglerFillDrawArrays(final org.teavm.jso.typedarrays.Int32Array c, final org.teavm.jso.typedarrays.Int32Array o, final int[] counts,
			final int[] firstIndices, final int start, final int n, final int bytes) {
		eaglerSetInts(c, org.teavm.jso.typedarrays.Int32Array.fromJavaArray(counts), start, n, 1);
		eaglerSetInts(o, org.teavm.jso.typedarrays.Int32Array.fromJavaArray(firstIndices), start, n, bytes);
	}

	@org.teavm.jso.JSBody(params = { "dst", "src", "start", "n", "mul" }, script = "for (var i = 0; i < n; i++) dst[i] = src[start + i] * mul;")
	private static native void eaglerSetInts(org.teavm.jso.typedarrays.Int32Array dst, org.teavm.jso.typedarrays.Int32Array src, int start, int n, int mul);

	@org.teavm.jso.JSBody(params = { "ext", "mode", "counts", "type", "offsets", "n" },
			script = "ext.multiDrawElementsWEBGL(mode, counts, 0, type, offsets, 0, n);")
	private static native void eaglerMultiDrawElements(org.teavm.jso.JSObject ext, int mode, org.teavm.jso.typedarrays.Int32Array counts, int type,
			org.teavm.jso.typedarrays.Int32Array offsets, int n);

	private static final java.util.Set<Long> loggedShortUboBinds = new java.util.HashSet<>();

	// ANGLE needs the whole uniform block, even when MC wrote fewer bytes.
	private void bindUbo(final WebGL2Uniform.Ubo ubo, final GpuBufferSlice slice) {
		final WebGL2Buffer buf = (WebGL2Buffer) slice.buffer();
		final int offset = (int) slice.offset();
		final int sliceLen = (int) slice.length();
		final int need = ubo.dataSize() > 0 ? ubo.dataSize() : ((sliceLen + 15) & ~15);
		int bindSize = sliceLen;
		if (need > sliceLen) {
			final int room = buf.glCapacity() - offset;
			bindSize = Math.min(need, room);
			final long key = (((long) ubo.blockBinding()) << 40) ^ (((long) sliceLen) << 20) ^ (need & 0xFFFFFL);
			if (bindSize < need && loggedShortUboBinds.size() < 32 && loggedShortUboBinds.add(key)) {
				System.err.println("eagler-webgl2: UBO range too short: binding=" + ubo.blockBinding() + " required=" + need + " available=" + room);
			}
		}
		this.gl.bindBufferRange(WebGL2Const.GL_UNIFORM_BUFFER, ubo.blockBinding(), buf.handle(), offset, bindSize);
	}

	private void bindTextureUnit(final int unit, final WebGL2TextureView view, final WebGL2Sampler sampler) {
		this.gl.activeTexture(WebGL2Const.GL_TEXTURE0 + unit);
		WebGL2Texture texture = view.texture();
		int target = texture.cubemap ? WebGL2Const.GL_TEXTURE_CUBE_MAP : WebGL2Const.GL_TEXTURE_2D;
		this.gl.bindTexture(target, texture.id);
		this.gl.bindSampler(unit, sampler == null ? null : sampler.getId());
		final int base = view.baseMipLevel();
		final int max = view.baseMipLevel() + view.mipLevels() - 1;
		if (texture.eaglerBaseLevel != base) {
			this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_BASE_LEVEL, base);
			texture.eaglerBaseLevel = base;
		}
		if (texture.eaglerMaxLevel != max) {
			this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_MAX_LEVEL, max);
			texture.eaglerMaxLevel = max;
		}
		if (sampler == null && !texture.eaglerNearestSet) {
			this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_MIN_FILTER, WebGL2Const.GL_NEAREST);
			this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_MAG_FILTER, WebGL2Const.GL_NEAREST);
			texture.eaglerNearestSet = true;
		}
	}

	/** Per-buffer emulation texture for a texel buffer (see WebGL2Buffer#markWritten). */
	static final class TexelCache {
		org.teavm.jso.webgl.WebGLTexture texture;
		int rows;
		long offset = -1L;
		long length = -1L;
		GpuFormat format;
		int version = -1;
	}

	/**
	 * Binds a texel-buffer slice as its emulation texture. The texture is cached on the buffer;
	 * only rows touched since the last upload are copied (GPU-side via PIXEL_UNPACK_BUFFER), so
	 * the terrain vertex heaps are not re-copied for every draw group, layer and frame.
	 */
	private void uploadTexelBuffer(final WebGL2Uniform.Utb utb, final GpuBufferSlice slice) {
		final int width = WebGL2ShaderTranslator.TEXEL_BUFFER_WIDTH;
		final GpuFormat format = utb.format;
		final int texelSize = format.blockSize();
		final int texels = (int) (slice.length() / texelSize);
		final int rows = Math.max(1, (texels + width - 1) / width);
		final WebGL2Buffer buffer = (WebGL2Buffer) slice.buffer();
		if (buffer.isClosed()) {
			return;
		}
		TexelCache cache = buffer.eaglerTexelCache instanceof TexelCache c ? c : null;
		if (cache == null) {
			cache = new TexelCache();
			buffer.eaglerTexelCache = cache;
		}
		this.gl.activeTexture(WebGL2Const.GL_TEXTURE0 + utb.samplerIndex);
		boolean full = cache.texture == null || cache.offset != slice.offset() || cache.length != slice.length() || cache.format != format;
		if (cache.texture == null || cache.rows < rows) {
			if (cache.texture != null) {
				this.gl.deleteTexture(cache.texture);
			}
			cache.texture = this.gl.createTexture();
			if (cache.texture == null) {
				cache.rows = 0;
				return; // context lost
			}
			cache.rows = rows;
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_2D, cache.texture);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_MIN_FILTER, WebGL2Const.GL_NEAREST);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_MAG_FILTER, WebGL2Const.GL_NEAREST);
			this.gl.texParameteri(WebGL2Const.GL_TEXTURE_2D, WebGL2Const.GL_TEXTURE_MAX_LEVEL, 0);
			this.gl.texStorage2D(WebGL2Const.GL_TEXTURE_2D, 1, WebGL2Const.toGlInternalId(format), width, rows);
			full = true;
		} else {
			this.gl.bindTexture(WebGL2Const.GL_TEXTURE_2D, cache.texture);
		}
		this.gl.bindSampler(utb.samplerIndex, null);
		if (texels <= 0) {
			cache.offset = slice.offset();
			cache.length = slice.length();
			cache.format = format;
			cache.version = buffer.eaglerVersion;
			return;
		}
		int firstTexel;
		int endTexel;
		if (full) {
			firstTexel = 0;
			endTexel = texels;
		} else if (cache.version != buffer.eaglerVersion) {
			long lo = Math.max(0L, buffer.eaglerDirtyLo - slice.offset());
			long hi = Math.min(slice.length(), buffer.eaglerDirtyHi - slice.offset());
			firstTexel = (int) Math.max(0L, lo / texelSize);
			endTexel = (int) Math.min(texels, (hi + texelSize - 1) / texelSize);
		} else {
			return; // texture already matches the buffer
		}
		cache.offset = slice.offset();
		cache.length = slice.length();
		cache.format = format;
		cache.version = buffer.eaglerVersion;
		buffer.clearDirty();
		if (endTexel <= firstTexel) {
			return;
		}
		final int ext = WebGL2Const.toGlExternalId(format);
		final int type = WebGL2Const.toGlType(format);
		final int fullRows = texels / width;
		final int rem = texels % width;
		final int r0 = firstTexel / width;
		final int r1 = (endTexel - 1) / width;
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_UNPACK_BUFFER, buffer.handle());
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ROW_LENGTH, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_PIXELS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_SKIP_ROWS, 0);
		this.gl.pixelStorei(WebGL2Const.GL_UNPACK_ALIGNMENT, 1);
		final int lastFullRow = Math.min(r1, fullRows - 1);
		if (lastFullRow >= r0) {
			this.gl.texSubImage2D(WebGL2Const.GL_TEXTURE_2D, 0, 0, r0, width, lastFullRow - r0 + 1, ext, type,
					(int) (slice.offset() + (long) r0 * width * texelSize));
		}
		if (rem > 0 && r1 >= fullRows) {
			this.gl.texSubImage2D(WebGL2Const.GL_TEXTURE_2D, 0, 0, fullRows, rem, 1, ext, type,
					(int) (slice.offset() + (long) fullRows * width * texelSize));
		}
		this.gl.bindBuffer(WebGL2Const.GL_PIXEL_UNPACK_BUFFER, null);
	}

	private boolean setupDraw(final WebGL2RenderPass renderPass, final int baseVertex) {
		WebGL2RenderPipeline pipeline = renderPass.pipeline;
		if (pipeline == null || pipeline.isClosed()) {
			return false;
		}
		WebGL2Program program = pipeline.program();
		boolean differentProgram = this.lastProgram != program;
		if (this.lastPipeline != pipeline || renderPass.pipelineDirty) {
			pipeline.applyState();
			this.lastPipeline = pipeline;
			renderPass.pipelineDirty = false;
		}
		if (differentProgram) {
			this.gl.useProgram(program.getProgramId());
			this.lastProgram = program;
		}
		Object vao = pipeline.bindVertexArray(renderPass.vertexBuffers, baseVertex, false, this.lastVertexArray != pipeline);
		this.lastVertexArray = pipeline;
		renderPass.vertexBufferDirty = false;

		if (renderPass.anyUniformDirty || differentProgram || program.hasTexelBuffers()) {
			renderPass.anyUniformDirty = false;
			for (int i = 0; i < renderPass.dirtyUniforms.length; i++) {
				WebGL2Uniform uniform = program.getUniform(i);
				if (!renderPass.dirtyUniforms[i] && !differentProgram) {
					// Texel buffers can be rewritten in place without the uniform being set again;
					// re-check their contents so terrain never draws from a stale emulation texture.
					if (!(uniform instanceof WebGL2Uniform.Utb)) {
						continue;
					}
					Object current = renderPass.uniforms.get(i);
					GpuBufferSlice currentSlice = current instanceof GpuBufferSlice s ? s
							: current instanceof GpuBuffer b ? b.slice() : null;
					if (currentSlice == null || !texelBufferStale(currentSlice)) {
						continue;
					}
				}
				renderPass.dirtyUniforms[i] = false;
				Object value = renderPass.uniforms.get(i);
				if (uniform == null || value == null) {
					continue;
				}
				if (uniform instanceof WebGL2Uniform.Ubo ubo) {
					if (value instanceof GpuBufferSlice slice) {
						this.bindUbo(ubo, slice);
					} else if (value instanceof GpuBuffer buffer) {
						this.bindUbo(ubo, buffer.slice());
					}
				} else if (uniform instanceof WebGL2Uniform.Sampler sampler) {
					if (value instanceof TextureViewAndSampler vs) {
						this.bindTextureUnit(sampler.samplerIndex(), (WebGL2TextureView) vs.view(), (WebGL2Sampler) vs.sampler());
					}
				} else if (uniform instanceof WebGL2Uniform.InputAttachment ia) {
					if (value instanceof WebGL2TextureView view) {
						// Reading a texture that is attached to the bound framebuffer is a feedback loop in
						// WebGL; such passes (OIT) render incorrectly rather than erroring the context.
						if (!this.subpassTargets.contains(view.texture())) {
							this.bindTextureUnit(ia.samplerIndex(), view, null);
						}
					}
				} else if (uniform instanceof WebGL2Uniform.Utb utb) {
					if (value instanceof GpuBufferSlice slice) {
						this.uploadTexelBuffer(utb, slice);
					} else if (value instanceof GpuBuffer buffer) {
						this.uploadTexelBuffer(utb, buffer.slice());
					}
				}
			}
		}

		if (renderPass.scissorStateDirty) {
			renderPass.scissorStateDirty = false;
			if (renderPass.isScissorEnabled()) {
				this.gl.enable(WebGL2Const.GL_SCISSOR_TEST);
				this.gl.scissor(renderPass.getScissorX(), renderPass.getScissorY(), renderPass.getScissorWidth(), renderPass.getScissorHeight());
			} else {
				this.gl.disable(WebGL2Const.GL_SCISSOR_TEST);
			}
		}
		return true;
	}

	@Override
	public void close() {
		if (this.transientMemory != null) {
			this.transientMemory.close();
		}
	}
}

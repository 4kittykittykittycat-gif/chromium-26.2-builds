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
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Supplier;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuOutOfMemoryException;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
import com.mojang.renderpearl.api.device.DeviceFeatures;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.DeviceLimits;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.backend.api.GpuSurfaceBackend;
import com.mojang.renderpearl.api.device.HintsAndWorkarounds;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;

import org.teavm.jso.webgl.WebGLTexture;

/**
 * Phase 3.3a WebGL2 implementation of com.mojang.renderpearl.backend.api.GpuDeviceBackend
 * — ported from com.mojang.renderpearl.backend.opengl.GlDevice. Constructed directly with a
 * live {@link WebGL2RenderingContextExt} (the game-side selection seam +
 * GpuBackend factory is Phase 3.3b). Key GL→WebGL2 changes per the recon:
 *  - DeviceFeatures are ALL false, isZZeroToOne=false (no glClipControl), and
 *    persistentMapping=false so the command encoder picks the Fallback transient
 *    path;
 *  - textures are per-mip glTexImage2D over TEXTURE_2D / TEXTURE_CUBE_MAP only;
 *  - the DirectStateAccess / FrameBufferCache / KHR_debug label layers collapse
 *    away (WebGL2 has no DSA; the encoder binds FBOs directly);
 *  - the command encoder is created lazily so a Device-only self-test does not
 *    drag the encoder/render-pass/transient graph (and its LWJGL/Vk signature
 *    references) into TeaVM reachability.
 */
public class WebGL2Device implements GpuDeviceBackend {

	private final WebGL2RenderingContextExt gl;
	private final DeviceInfo deviceInfo;
	private final boolean anisotropySupported;
	private final WebGL2VertexArray vertexArrayCache;

	private WebGL2CommandEncoder encoder;

	public WebGL2Device(final WebGL2RenderingContextExt gl, final GpuDebugOptions debugOptions) {
		this.gl = gl;
		this.vertexArrayCache = new WebGL2VertexArray(gl);

		Set<String> enabledExtensions = new HashSet<>();
		int maxAnisotropy = 1;
		boolean aniso = false;
		if (gl.getExtension("EXT_texture_filter_anisotropic") != null) {
			aniso = true;
			enabledExtensions.add("EXT_texture_filter_anisotropic");
			maxAnisotropy = (int) gl.getParameterf(34047); // MAX_TEXTURE_MAX_ANISOTROPY_EXT
			if (maxAnisotropy < 1) {
				maxAnisotropy = 1;
			}
		}
		this.anisotropySupported = aniso;
		if (gl.getExtension("EXT_color_buffer_float") != null) {
			enabledExtensions.add("EXT_color_buffer_float");
		}

		String renderer = safeStr(gl.getParameterString(WebGL2Const.GL_RENDERER), "WebGL 2.0");
		String vendor = safeStr(gl.getParameterString(WebGL2Const.GL_VENDOR), "unknown");
		String version = safeStr(gl.getParameterString(WebGL2Const.GL_VERSION), "WebGL 2.0");

		int maxTextureSize = gl.getParameteri(WebGL2Const.GL_MAX_TEXTURE_SIZE);
		int maxColorAttachments = gl.getParameteri(WebGL2Const.GL_MAX_COLOR_ATTACHMENTS);
		int uboAlign = gl.getParameteri(WebGL2Const.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT);
		if (uboAlign <= 0) {
			uboAlign = 256;
		}

		// Eagler: batched terrain drawing (one multiDrawElementsWEBGL per up to 256 chunk sections).
		eaglerMultiDrawExt = null;
		net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.enabled = false;
		try {
			final int stride = net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.SECTION_STRIDE;
			final int alignEntries = uboAlign % stride == 0 ? uboAlign / stride : (stride % uboAlign == 0 ? 1 : -1);
			final int maxBlock = gl.getParameteri(35376 /* MAX_UNIFORM_BLOCK_SIZE */);
			if (alignEntries > 0 && maxBlock >= net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.BATCH * stride && !eaglerMultiDrawDisabledByUrl()) {
				org.teavm.jso.JSObject ext = gl.getExtension("WEBGL_multi_draw");
				if (ext != null) {
					eaglerMultiDrawExt = ext;
					net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.alignEntries = alignEntries;
					net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.enabled = true;
					enabledExtensions.add("WEBGL_multi_draw");
				}
			}
		} catch (Throwable t) {
			eaglerMultiDrawExt = null;
			net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.enabled = false;
		}

		// maxTexelBufferElements: texel buffers are emulated by 4096-wide 2D textures.
		DeviceLimits limits = new DeviceLimits(maxAnisotropy, uboAlign, maxTextureSize, 1L << 31, 0, 0,
				WebGL2ShaderTranslator.TEXEL_BUFFER_WIDTH * Math.min(maxTextureSize, 16384));
		// ALL device features false: no multiDraw*, no drawIndirect, no baseInstance, no persistent mapping.
		DeviceFeatures features = new DeviceFeatures(false, false, false, false, false, false, false, false, false);
		this.deviceInfo = new DeviceInfo(renderer, vendor, version, /* isZZeroToOne */ false, "WebGL2", 0.0F, limits, features,
				Collections.unmodifiableSet(enabledExtensions), new HintsAndWorkarounds(false, false, false, false), DeviceType.OTHER);
	}

	/** WEBGL_multi_draw when terrain batching is on, else null. */
	static org.teavm.jso.JSObject eaglerMultiDrawExt;

	@org.teavm.jso.JSBody(script = "try { return /[?&]multidraw=off/.test(location.search); } catch (e) { return false; }")
	private static native boolean eaglerMultiDrawDisabledByUrl();

	private static String safeStr(final String s, final String fallback) {
		return s == null ? fallback : s;
	}

	public WebGL2RenderingContextExt gl() {
		return this.gl;
	}

	public WebGL2VertexArray vertexArrayCache() {
		return this.vertexArrayCache;
	}

	@Override
	public GpuSurfaceBackend createSurface(final long windowHandle, final java.util.function.BooleanSupplier isIconified, final boolean dxgi) {
		return new WebGL2Surface(this.gl);
	}

	@Override
	public CommandEncoderBackend createCommandEncoder() {
		if (this.encoder == null) {
			this.encoder = new WebGL2CommandEncoder(this);
		}
		return this.encoder;
	}

	@Override
	public GpuSampler createSampler(final AddressMode addressModeU, final AddressMode addressModeV, final FilterMode minFilter,
			final FilterMode magFilter, final int maxAnisotropy, final OptionalDouble maxLod) {
		return new WebGL2Sampler(this.gl, addressModeU, addressModeV, minFilter, magFilter, maxAnisotropy, maxLod, this.anisotropySupported);
	}

	@Override
	public GpuTexture createTexture(String label, final @GpuTexture.Usage int usage, final GpuFormat format, final int width, final int height,
			final int depthOrLayers, final int mipLevels) {
		boolean isCubemap = (usage & 16) != 0;
		WebGLTexture id = this.gl.createTexture();
		if (id == null) {
			throw new GpuOutOfMemoryException("Could not create texture object of " + width + "x" + height);
		}
		try {
		if (label == null) {
			label = "webgl2-tex";
		}
		int target = isCubemap ? WebGL2Const.GL_TEXTURE_CUBE_MAP : WebGL2Const.GL_TEXTURE_2D;
		this.gl.bindTexture(target, id);
		this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_MAX_LEVEL, mipLevels - 1);
		this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_BASE_LEVEL, 0);
		if (format.hasDepthAspect()) {
			this.gl.texParameteri(target, WebGL2Const.GL_TEXTURE_COMPARE_MODE, 0);
		}

		int glInternalID = WebGL2Const.toGlInternalId(format);
		int glExternalID = WebGL2Const.toGlExternalId(format);
		int glType = WebGL2Const.toGlType(format);
		if (glInternalID == 0 || glExternalID == 0 || glType == 0) {
			throw new IllegalArgumentException(format + " format cannot be used to create textures");
		}

		// Eagler: WebGL getError() returns the FIRST error since the previous getError() call,
		// so an unrelated error left by an earlier draw/UBO/upload (e.g. the sampler/format-
		// mismatch warnings) would be MISATTRIBUTED to this texImage2D and crash the game (the
		// intermittent vignette 1282). Drain any stale error here so the check after texImage2D
		// reflects ONLY this texture's real errors.
		for (int drain = 0; drain < 64 && this.gl.getError() != WebGL2Const.GL_NO_ERROR; drain++) {
		}

		if (isCubemap) {
			for (int cubeTarget : WebGL2Const.CUBEMAP_TARGETS) {
				for (int i = 0; i < mipLevels; i++) {
					this.gl.texImage2D(cubeTarget, i, glInternalID, width >> i, height >> i, 0, glExternalID, glType,
							(org.teavm.jso.typedarrays.ArrayBufferView) null);
				}
			}
		} else {
			for (int i = 0; i < mipLevels; i++) {
				this.gl.texImage2D(target, i, glInternalID, width >> i, height >> i, 0, glExternalID, glType,
						(org.teavm.jso.typedarrays.ArrayBufferView) null);
			}
		}

		int error = this.gl.getError();
		if (error == WebGL2Const.GL_OUT_OF_MEMORY) {
			throw new GpuOutOfMemoryException("Could not allocate texture of " + width + "x" + height + " for " + label);
		}
		if (error != WebGL2Const.GL_NO_ERROR) {
			// getError() returns the FIRST error since the last check, so this may be a
			// stale error left by an earlier draw/upload rather than this texImage2D
			// (that is exactly how a UBO-bind 1282 got misattributed to a texture). Name
			// the format/dims so the real cause is at least narrowable from the report.
			throw new IllegalStateException("WebGL error " + error + " creating texture '" + label + "' ("
					+ format + " " + width + "x" + height + " mips=" + mipLevels + " internal=" + glInternalID
					+ " external=" + glExternalID + " type=" + glType + "); note: may be a stale error from a"
					+ " prior GL call (glGetError is deferred).");
		}
		return new WebGL2Texture(this.gl, usage, label, format, width, height, depthOrLayers, mipLevels, id);
		} catch (RuntimeException | Error exception) {
			try {
				this.gl.deleteTexture(id);
			} catch (RuntimeException | Error cleanupException) {
				exception.addSuppressed(cleanupException);
			}

			throw exception;
		}
	}

	@Override
	public GpuTextureView createTextureView(final GpuTexture texture, final int baseMipLevel, final int mipLevels) {
		return new WebGL2TextureView((WebGL2Texture) texture, baseMipLevel, mipLevels);
	}

	@Override
	public GpuBuffer createBuffer(final Supplier<String> label, final @GpuBuffer.Usage int usage, final long size) {
		return new WebGL2Buffer(this.gl, usage, size, null);
	}

	@Override
	public GpuBuffer createBuffer(final Supplier<String> label, final @GpuBuffer.Usage int usage, final ByteBuffer data) {
		return new WebGL2Buffer(this.gl, usage, data.remaining(), data);
	}

	@Override
	public List<String> getLastDebugMessages() {
		return Collections.emptyList();
	}

	@Override
	public boolean isDebuggingEnabled() {
		return false;
	}

	@Override
	public BackendRenderPipeline.Pending compilePipeline(final CompiledRenderPipeline.CreateInfo createInfo) {
		// The SpvModules carry preprocessed GLSL (see the browser GlslCompiler shadow) and are closed
		// by the caller right after this returns, so grab the text now.
		String vertexSource = null;
		String fragmentSource = null;
		String vertexName = createInfo.name();
		String fragmentName = createInfo.name();
		for (SpvModule module : createInfo.shaders()) {
			String text = moduleText(module);
			if (module.type() == ShaderType.VERTEX) {
				vertexSource = text;
				vertexName = module.name();
			} else if (module.type() == ShaderType.FRAGMENT) {
				fragmentSource = text;
				fragmentName = module.name();
			}
		}
		if (vertexSource == null || fragmentSource == null) {
			System.err.println("eagler-webgl2: pipeline " + createInfo.name() + " lacks a vertex or fragment stage");
			return BackendRenderPipeline.Pending.NULL;
		}
		final String vsh = vertexSource;
		final String fsh = fragmentSource;
		final String vshName = vertexName;
		final String fshName = fragmentName;
		return () -> {
			WebGL2ShaderModule vs = WebGL2ShaderModule.INVALID_SHADER;
			WebGL2ShaderModule fs = WebGL2ShaderModule.INVALID_SHADER;
			WebGL2Program program = null;
			try {
				vs = WebGL2Program.compileShaderModule(this.gl, vsh, vshName, ShaderType.VERTEX);
				fs = WebGL2Program.compileShaderModule(this.gl, fsh, fshName, ShaderType.FRAGMENT);
				if (vs == WebGL2ShaderModule.INVALID_SHADER || fs == WebGL2ShaderModule.INVALID_SHADER) {
					System.err.println("eagler-webgl2: couldn't compile pipeline " + createInfo.name());
					return null;
				}
				program = WebGL2Program.link(this.gl, vs, fs, null, createInfo.name());
				program.setupUniforms(createInfo.uniforms());
				WebGL2RenderPipeline pipeline = new WebGL2RenderPipeline(this, createInfo, program);
				program = null;
				return pipeline;
			} catch (RuntimeException e) {
				// A broken driver/shader must cost one pipeline (that draw is skipped), never the game.
				System.err.println("eagler-webgl2: couldn't link pipeline " + createInfo.name() + ": " + e);
				if (program != null) {
					try {
						program.close();
					} catch (RuntimeException ignored) {
					}
				}
				return null;
			} finally {
				// setupUniforms and the pipeline constructor bind a null program / VAO behind the encoder.
				this.invalidateCachedBindings();
				if (vs != WebGL2ShaderModule.INVALID_SHADER) {
					vs.close();
				}
				if (fs != WebGL2ShaderModule.INVALID_SHADER) {
					fs.close();
				}
			}
		};
	}

	private static String moduleText(final SpvModule module) {
		if (module instanceof com.mojang.renderpearl.frontend.shaders.SPIRVModule spirv) {
			return spirv.glslSource();
		}
		java.nio.ByteBuffer dup = module.spv().duplicate();
		byte[] bytes = new byte[dup.remaining()];
		dup.get(bytes);
		return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
	}

	/** See WebGL2CommandEncoder#invalidateCachedBindings. */
	void invalidateCachedBindings() {
		if (this.encoder != null) {
			this.encoder.invalidateCachedBindings();
		}
	}

	@Override
	public void close() {
		if (this.encoder != null) {
			this.encoder.close();
		}
	}

	@Override
	public GpuQueryPool createTimestampQueryPool(final int size) {
		return new WebGL2QueryPool(size);
	}

	@Override
	public long getTimestampCalibrationOffset() {
		return 0L; // timestamp queries unsupported on WebGL2
	}

	@Override
	public DeviceInfo getDeviceInfo() {
		return this.deviceInfo;
	}


}

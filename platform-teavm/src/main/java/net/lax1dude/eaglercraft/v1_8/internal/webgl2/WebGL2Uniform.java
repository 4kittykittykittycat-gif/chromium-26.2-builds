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

import org.teavm.jso.webgl.WebGLUniformLocation;

/**
 * Ported from com.mojang.renderpearl.backend.opengl.Uniform, PRUNED to drop the Utb (texel
 * buffer) variant: WebGL2 has no TBO, and the recon confirms the only TBO
 * consumer (clouds isamplerBuffer) is rewritten out of the web shader set. So a
 * WebGL2 uniform is either a std140 uniform-block binding (Ubo) or a texture
 * sampler unit (Sampler).
 */
public sealed interface WebGL2Uniform permits WebGL2Uniform.Ubo, WebGL2Uniform.Sampler, WebGL2Uniform.InputAttachment, WebGL2Uniform.Utb {

	/**
	 * @param blockBinding the UBO binding index this block was assigned
	 * @param dataSize     GL_UNIFORM_BLOCK_DATA_SIZE (ANGLE rejects a smaller bindBufferRange)
	 */
	record Ubo(int blockBinding, int dataSize) implements WebGL2Uniform {
	}

	record Sampler(int samplerIndex) implements WebGL2Uniform {
	}

	record InputAttachment(int samplerIndex) implements WebGL2Uniform {
	}

	/** Texel buffer emulated by a 2D texture of width WebGL2ShaderTranslator.TEXEL_BUFFER_WIDTH. */
	final class Utb implements WebGL2Uniform {
		public final int samplerIndex;
		public final com.mojang.renderpearl.api.GpuFormat format;
		public org.teavm.jso.webgl.WebGLTexture texture;
		public int allocatedRows = 0;
		public Object lastBuffer;
		public long lastOffset = -1L;
		public long lastLength = -1L;
		public int lastVersion = -1;

		public Utb(final int samplerIndex, final com.mojang.renderpearl.api.GpuFormat format) {
			this.samplerIndex = samplerIndex;
			this.format = format;
		}
	}
}

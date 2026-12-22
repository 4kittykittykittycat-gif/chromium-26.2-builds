package com.mojang.renderpearl.frontend.shaders;


import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.util.ShaderCompileException;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.nio.ByteBuffer;

/**
 * Eagler 26.4 browser shadow: the desktop validator inspects SPIR-V with the native spvc
 * library. In the browser modules carry GLSL text, and WebGL's own compiler/linker reports
 * errors, so validation is skipped here.
 */
public class PipelineValidator {
	public static void validateSPIRV(final String name, final ByteBuffer spv, final ShaderType type) throws ShaderCompileException {
	}

	public static void validatePipelineCreateInfo(final DeviceInfo deviceInfo, final CompiledRenderPipeline.CreateInfo createInfo)
			throws ShaderCompileException {
	}
}

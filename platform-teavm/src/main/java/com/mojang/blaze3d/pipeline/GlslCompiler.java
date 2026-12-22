package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.util.ShaderCompileException;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.UncheckedAutoCloseable;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.ShaderDefines;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * Eagler 26.4 browser shadow of GlslCompiler. Desktop 26.4 compiles GLSL to SPIR-V with the
 * native shaderc library; the browser cannot. Instead this resolves #include directives and
 * injects the pipeline's #defines, then returns the preprocessed GLSL text (UTF-8). The shadow
 * SPIRVModule reflects that text, and the WebGL2 backend translates it to GLSL ES 3.00.
 */
public class GlslCompiler implements UncheckedAutoCloseable {
	public GlslCompiler() {
	}

	@Override
	public void close() {
	}

	public ByteBuffer compileToSpv(final String name, final String source, final ShaderType type, final ShaderDefines shaderDefines,
			final ShaderSource shaderSource, final DeviceInfo deviceInfo) throws ShaderCompileException {
		StringBuilder defines = new StringBuilder();
		for (Entry<String, String> macro : shaderDefines.values().entrySet()) {
			defines.append("#define ").append(macro.getKey()).append(' ').append(macro.getValue()).append('\n');
		}
		for (String flag : shaderDefines.flags()) {
			defines.append("#define ").append(flag).append('\n');
		}
		String expanded = expandIncludes(source, shaderSource, new HashSet<>(), 0, name);
		String text = insertAfterVersion(expanded, defines.toString());
		return ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8));
	}

	private static String insertAfterVersion(final String source, final String inject) {
		if (inject.isEmpty()) {
			return source;
		}
		int idx = source.indexOf("#version");
		if (idx < 0) {
			return inject + source;
		}
		int eol = source.indexOf('\n', idx);
		if (eol < 0) {
			return source + "\n" + inject;
		}
		return source.substring(0, eol + 1) + inject + source.substring(eol + 1);
	}

	private static String expandIncludes(final String source, final ShaderSource shaderSource, final Set<String> seen, final int depth,
			final String name) throws ShaderCompileException {
		if (depth > 32) {
			throw new ShaderCompileException("Include depth exceeded in " + name);
		}
		StringBuilder out = new StringBuilder(source.length() + 256);
		for (String line : source.split("\n", -1)) {
			String trimmed = line.trim();
			if (trimmed.startsWith("#include")) {
				String rest = trimmed.substring("#include".length()).trim();
				String requested = null;
				if (rest.length() >= 2 && (rest.charAt(0) == '<' || rest.charAt(0) == '"')) {
					char close = rest.charAt(0) == '<' ? '>' : '"';
					int end = rest.indexOf(close, 1);
					if (end > 0) {
						requested = rest.substring(1, end);
					}
				}
				if (requested == null) {
					throw new ShaderCompileException("Malformed #include in " + name + ": " + trimmed);
				}
				Identifier id = Identifier.tryParse(requested);
				if (id == null) {
					throw new ShaderCompileException("Malformed include id in " + name + ": " + requested);
				}
				ShaderSource.CachedIncludeSource include = shaderSource.getInclude(id);
				if (include == null || include.error()) {
					throw new ShaderCompileException("Missing include " + id + " in " + name);
				}
				// Like shaderc, include every time; the vanilla includes carry #ifndef guards and
				// includes may sit inside #if branches, so deduplicating textually would be wrong.
				out.append(expandIncludes(include.content(), shaderSource, seen, depth + 1, name)).append('\n');
				continue;
			}
			out.append(line).append('\n');
		}
		return out.toString();
	}
}

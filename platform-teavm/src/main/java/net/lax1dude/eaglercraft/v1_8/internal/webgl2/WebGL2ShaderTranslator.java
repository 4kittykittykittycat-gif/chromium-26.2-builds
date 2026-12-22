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

import com.mojang.renderpearl.api.pipeline.ShaderType;

/**
 * Phase 3.3a (recon §4, work item 3): the small "#version 330" → "#version 300
 * es" translation pass applied AFTER the game's CPU-side GlslPreprocessor output.
 *
 * MC 26.2 core shaders are all "#version 330" and already declare explicit
 * {@code out vec4} fragment outputs, std140 UBO blocks, texelFetch/textureLod,
 * gl_VertexID — all valid in GLSL ES 3.00. The only edits WebGL2 requires:
 *   1. rewrite the {@code #version 330 [core]} line to {@code #version 300 es}
 *   2. inject default precision qualifiers after the version line (mandatory in
 *      ES for fragment shaders; harmless in vertex shaders, so we match on both
 *      when the source lacks an explicit "precision" of its own).
 * Everything else is passed through untouched.
 */
public final class WebGL2ShaderTranslator {

	private WebGL2ShaderTranslator() {
	}

	private static final String ES_HEADER = "#version 300 es\n";
	private static final String EAGLER_PACK_HEADER =
			"#define EAGLER_WEBGL2 1\n#define EAGLER_SHADER_PACK_API 1\n";
	private static final int MAX_SHADER_SOURCE_CHARS = 2 * 1024 * 1024;
	private static final String FRAGMENT_PRECISION =
			"precision highp float;\nprecision highp int;\nprecision highp sampler2D;\nprecision highp samplerCube;\n";
	private static final String VERTEX_PRECISION =
			"precision highp float;\nprecision highp int;\n";

	/**
	 * @param source the preprocessed GLSL 330 source (defines already injected).
	 * @param type   VERTEX or FRAGMENT (controls the precision block injected).
	 * @return GLSL ES 3.00 source ready for glShaderSource.
	 */
	private static final String SAMPLER_PRECISION =
			"precision highp sampler2D;\nprecision highp isampler2D;\nprecision highp usampler2D;\nprecision highp samplerCube;\n"
			+ "precision highp sampler3D;\nprecision highp sampler2DArray;\nprecision highp sampler2DShadow;\n";

	/** Width (in texels) of the 2D textures that emulate texel buffers. Must match WebGL2CommandEncoder. */
	public static final int TEXEL_BUFFER_WIDTH = 4096;

	private static final String TEXEL_BUFFER_HELPERS =
			"vec4 _eagler_tbFetch(highp sampler2D s, int i) { return texelFetch(s, ivec2(i & 4095, i >> 12), 0); }\n"
			+ "ivec4 _eagler_tbFetch(highp isampler2D s, int i) { return texelFetch(s, ivec2(i & 4095, i >> 12), 0); }\n"
			+ "uvec4 _eagler_tbFetch(highp usampler2D s, int i) { return texelFetch(s, ivec2(i & 4095, i >> 12), 0); }\n";

	private static final java.util.regex.Pattern VARYING = java.util.regex.Pattern.compile(
			"layout\\s*\\(\\s*location\\s*=\\s*(\\d+)\\s*\\)\\s*((?:(?:flat|smooth|noperspective|centroid|highp|mediump|lowp)\\s+)*)(in|out)\\s+(\\w+)\\s+(\\w+)");
	private static final java.util.regex.Pattern SUBPASS_DECL = java.util.regex.Pattern.compile(
			"layout\\s*\\(\\s*input_attachment_index\\s*=\\s*\\d+\\s*\\)\\s*uniform\\s+subpassInput\\s+(\\w+)\\s*;");
	private static final java.util.regex.Pattern SUBPASS_LOAD = java.util.regex.Pattern.compile("subpassLoad\\s*\\(\\s*(\\w+)\\s*\\)");
	private static final java.util.regex.Pattern BUFFER_SAMPLER_VAR = java.util.regex.Pattern.compile("\\b([iu]?)samplerBuffer\\s+(\\w+)");

	/**
	 * Rewrites the 26.4 Vulkan-flavoured GLSL 330 dialect (written for shaderc) into GLSL ES 3.00:
	 * varyings are matched by location (renamed to _eagler_vN since WebGL matches by name),
	 * gl_VertexIndex/gl_InstanceIndex map to their GL names, subpass inputs become sampler2D
	 * texelFetch at gl_FragCoord, and texel buffers become 2D textures of fixed width.
	 */
	/**
	 * Desktop GLSL 330 converts int to float implicitly; GLSL ES 3.00 does not. These are the
	 * places in the 26.4 vanilla shaders that rely on it (found by compiling every core shader
	 * in a WebGL2 context), rewritten with explicit conversions.
	 */
	private static final String[][] IMPLICIT_CONVERSION_FIXUPS = {
			{ "\\(gl_VertexID >> 3\\) / 1000\\.0", "float(gl_VertexID >> 3) / 1000.0" },
			{ "textureLod\\(([^;]*?), MipMapLevel\\)", "textureLod($1, float(MipMapLevel))" },
			{ "\\(uv / 255\\.0\\)", "(vec2(uv) / 255.0)" },
			{ "linear_fog_value\\(([^,;]+), 0, ", "linear_fog_value($1, 0.0, " },
			{ "floor\\(([^;]*?) \\* 16\\) / 15\\b", "floor($1 * 16.0) / 15.0" },
			{ "clamp\\(-log\\(max\\(transmittance, 0\\.0001\\)\\), 0, 4\\.0\\)", "clamp(-log(max(transmittance, 0.0001)), 0.0, 4.0)" },
			{ "1\\.0f / TextureSize\\b", "1.0f / vec2(TextureSize)" },
			{ "= brightnessUint / 255\\.0", "= float(brightnessUint) / 255.0" },
			{ "\\+ \\(ChunkPosition - CameraBlockPos\\)", "+ vec3(ChunkPosition - CameraBlockPos)" },
			{ "totalAbsorbance == 0\\)", "totalAbsorbance == 0.0)" },
			{ "originalDepth \\* \\(OIT_NUMBER_OF_DEPTH_BINS - 1\\)", "originalDepth * float(OIT_NUMBER_OF_DEPTH_BINS - 1)" },
			{ "depthMeasuredInBins >= OIT_NUMBER_OF_DEPTH_BINS \\?", "depthMeasuredInBins >= float(OIT_NUMBER_OF_DEPTH_BINS) ?" },
	};

	/** Cheap substring guards so the (slow on TeaVM) regexes only run on shaders that need them. */
	private static final String[] FIXUP_TRIGGERS = { "gl_VertexID >> 3", "MipMapLevel", "uv / 255.0", "linear_fog_value(", " * 16) / 15",
			"transmittance, 0.0001", "TextureSize", "brightnessUint / 255.0", "ChunkPosition - CameraBlockPos",
			"totalAbsorbance == 0)", "originalDepth * (OIT_NUMBER_OF_DEPTH_BINS - 1)", "depthMeasuredInBins >= OIT_NUMBER_OF_DEPTH_BINS" };

	private static final java.util.regex.Pattern CHUNK_SECTION_BLOCK = java.util.regex.Pattern
			.compile("layout\\s*\\(\\s*std140\\s*\\)\\s*uniform\\s+ChunkSection\\s*\\{[^}]*\\}\\s*;");

	private static final String EAGLER_CHUNK_SECTION_ARRAY = "struct EaglerChunkSection { ivec3 eaglerPos; float eaglerVis; ivec2 eaglerOffsets; ivec2 eaglerPad; };\n"
			+ "layout(std140) uniform ChunkSection { EaglerChunkSection eaglerSections["
			+ net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.BATCH + "]; };\n"
			+ "#define ChunkPosition (eaglerSections[gl_DrawID].eaglerPos)\n"
			+ "#define ChunkVisibility (eaglerSections[gl_DrawID].eaglerVis)\n"
			+ "#define BufferStartOffsets (eaglerSections[gl_DrawID].eaglerOffsets)\n";

	private static String stripBlock(final String code, final java.util.regex.Matcher m) {
		return code.substring(0, m.start()) + code.substring(m.end());
	}

	/** True if the code (block removed) still references a ChunkSection member. */
	private static boolean usesSectionFields(final String code) {
		return java.util.regex.Pattern.compile("\\b(ChunkPosition|ChunkVisibility|BufferStartOffsets)\\b").matcher(code).find();
	}

	public static String rewriteDialect(final String source, final ShaderType type) {
		String code = stripComments(source);
		StringBuilder kept = new StringBuilder(code.length());
		for (String line : code.split("\n", -1)) {
			String t = line.trim();
			if (t.startsWith("#extension") && (t.contains("GL_ARB_") || t.contains("GL_EXT_") || t.contains("GL_GOOGLE_"))) {
				continue;
			}
			kept.append(line).append('\n');
		}
		code = kept.toString();
		code = code.replace("gl_VertexIndex", "gl_VertexID").replace("gl_InstanceIndex", "gl_InstanceID");

		// varyings: vertex outputs and fragment inputs. Vertex inputs and fragment outputs keep layout(location).
		String varyingQualifier = type == ShaderType.VERTEX ? "out" : type == ShaderType.FRAGMENT ? "in" : null;
		java.util.Map<String, String> renames = new java.util.LinkedHashMap<>();
		if (varyingQualifier != null) {
			java.util.regex.Matcher m = VARYING.matcher(code);
			StringBuffer sb = new StringBuffer(); // TeaVM lacks the StringBuilder overloads
			while (m.find()) {
				if (m.group(3).equals(varyingQualifier)) {
					String newName = "_eagler_v" + m.group(1);
					renames.put(m.group(5), newName);
					m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(m.group(2) + m.group(3) + " " + m.group(4) + " " + newName));
				} else {
					m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(m.group(0)));
				}
			}
			m.appendTail(sb);
			code = sb.toString();
			if (!renames.isEmpty()) {
				code = renameIdentifiers(code, renames);
			}
		}

		for (int f = 0; f < IMPLICIT_CONVERSION_FIXUPS.length; f++) {
			if (code.contains(FIXUP_TRIGGERS[f])) {
				code = code.replaceAll(IMPLICIT_CONVERSION_FIXUPS[f][0], IMPLICIT_CONVERSION_FIXUPS[f][1]);
			}
		}

		// subpass inputs
		if (code.contains("subpass")) {
			code = SUBPASS_DECL.matcher(code).replaceAll("uniform highp sampler2D $1;");
			code = SUBPASS_LOAD.matcher(code).replaceAll("texelFetch($1, ivec2(gl_FragCoord.xy), 0)");
		}

		// texel buffers
		boolean usesTexelBuffers = false;
		java.util.Set<String> bufferNames = new java.util.HashSet<>();
		java.util.regex.Matcher bm = BUFFER_SAMPLER_VAR.matcher(code.contains("samplerBuffer") ? code : "");
		while (bm.find()) {
			bufferNames.add(bm.group(2));
			usesTexelBuffers = true;
		}
		if (usesTexelBuffers) {
			code = code.replaceAll("\\busamplerBuffer\\b", "usampler2D").replaceAll("\\bisamplerBuffer\\b", "isampler2D")
					.replaceAll("\\bsamplerBuffer\\b", "sampler2D");
			for (String name : bufferNames) {
				code = code.replaceAll("\\btexelFetch\\s*\\(\\s*" + java.util.regex.Pattern.quote(name) + "\\s*,", "_eagler_tbFetch(" + name + ",");
			}
		}

		// Eagler terrain batching: ChunkSection becomes an array indexed by gl_DrawID (vertex) and
		// is dropped from fragment shaders, which never read it.
		boolean eaglerMultiDraw = false;
		if (net.lax1dude.eaglercraft.v1_8.render.EaglerTerrainMultiDraw.enabled && code.contains("uniform ChunkSection")) {
			java.util.regex.Matcher cs = CHUNK_SECTION_BLOCK.matcher(code);
			if (cs.find()) {
				if (type == ShaderType.VERTEX) {
					code = code.substring(0, cs.start()) + EAGLER_CHUNK_SECTION_ARRAY + code.substring(cs.end());
					eaglerMultiDraw = true;
				} else if (!usesSectionFields(stripBlock(code, cs))) {
					code = stripBlock(code, cs);
				}
			}
		}

		int versionIdx = code.indexOf("#version");
		String header;
		String body;
		if (versionIdx < 0) {
			header = "";
			body = code;
		} else {
			int lineEnd = code.indexOf('\n', versionIdx);
			header = code.substring(0, versionIdx);
			body = lineEnd < 0 ? "" : code.substring(lineEnd + 1);
		}
		String precision = type == ShaderType.FRAGMENT ? FRAGMENT_PRECISION : VERTEX_PRECISION;
		StringBuilder out = new StringBuilder(body.length() + 1024);
		out.append(ES_HEADER);
		if (eaglerMultiDraw) {
			out.append("#extension GL_ANGLE_multi_draw : require\n");
		}
		out.append(EAGLER_PACK_HEADER).append(header);
		out.append("precision highp float;\nprecision highp int;\n").append(SAMPLER_PRECISION);
		// helpers must come after any #define lines but before first use; a #version-relative
		// position is safe because functions may be declared anywhere at global scope before use.
		if (usesTexelBuffers) {
			// insert after the last leading preprocessor line block
			int insertAt = 0;
			String[] lines = body.split("\n", -1);
			int offset = 0;
			for (String line : lines) {
				String t = line.trim();
				if (t.isEmpty() || t.startsWith("#")) {
					offset += line.length() + 1;
					continue;
				}
				break;
			}
			insertAt = Math.min(offset, body.length());
			out.append(body, 0, insertAt).append(TEXEL_BUFFER_HELPERS).append(body.substring(insertAt));
		} else {
			out.append(body);
		}
		return out.toString();
	}

	/**
	 * Single-pass identifier rename (not after '.'), replacing a per-name lookbehind regex that
	 * TeaVM's java.util.regex runs very slowly on full shader sources.
	 */
	private static String renameIdentifiers(final String code, final java.util.Map<String, String> renames) {
		StringBuilder out = new StringBuilder(code.length() + 256);
		int n = code.length();
		int i = 0;
		while (i < n) {
			char c = code.charAt(i);
			if (Character.isLetter(c) || c == '_') {
				int start = i;
				while (i < n && (Character.isLetterOrDigit(code.charAt(i)) || code.charAt(i) == '_')) {
					i++;
				}
				String ident = code.substring(start, i);
				String repl = renames.get(ident);
				if (repl != null && (start == 0 || code.charAt(start - 1) != '.')) {
					out.append(repl);
				} else {
					out.append(ident);
				}
			} else if (Character.isDigit(c)) {
				int start = i;
				while (i < n && (Character.isLetterOrDigit(code.charAt(i)) || code.charAt(i) == '_' || code.charAt(i) == '.')) {
					i++;
				}
				out.append(code, start, i);
			} else {
				out.append(c);
				i++;
			}
		}
		return out.toString();
	}

	public static String translate(final String source, final ShaderType type) {
		if (source == null) {
			throw new IllegalArgumentException("shader source is null");
		}
		if (source.length() > MAX_SHADER_SOURCE_CHARS) {
			throw new IllegalArgumentException("shader source exceeds the 2 MiB WebGL2 safety limit");
		}
		return rewriteDialect(source, type);
	}

	/**
	 * Validate the portable core/post subset before allocating driver objects. Iris-style shadow,
	 * compute, image and shader-storage passes require a later dedicated render graph.
	 */
	public static void validateCompatible(final String source) {
		if (source == null) {
			throw new IllegalArgumentException("shader source is null");
		}
		if (source.length() > MAX_SHADER_SOURCE_CHARS) {
			throw new IllegalArgumentException("shader source exceeds the 2 MiB WebGL2 safety limit");
		}

		String code = stripComments(source);
		int version = parseVersion(code);
		if (version > 330) {
			throw new IllegalArgumentException("GLSL " + version + " requires desktop OpenGL newer than the WebGL2 shader layer");
		}
		reject(code, "samplerBuffer", "texture-buffer samplers");
		reject(code, "image2D", "image load/store");
		reject(code, "image3D", "image load/store");
		reject(code, "atomic_uint", "atomic counters");
		reject(code, "gl_InvocationID", "geometry/tessellation stages");
		reject(code, "GL_ARB_", "desktop GL_ARB extensions");
		reject(code, "GL_NV_", "vendor-specific GL_NV extensions");
		reject(code, "GL_AMD_", "vendor-specific GL_AMD extensions");
		if (code.matches("(?s).*layout\\s*\\([^)]*\\bbinding\\s*=.*")) {
			throw new IllegalArgumentException("explicit layout(binding=...) is not available in GLSL ES 3.00");
		}
	}

	private static void reject(final String code, final String token, final String feature) {
		if (code.contains(token)) {
			throw new IllegalArgumentException(feature + " are not supported by WebGL2 shader packs");
		}
	}

	private static int parseVersion(final String source) {
		int at = source.indexOf("#version");
		if (at < 0) {
			return 0;
		}
		int i = at + 8;
		while (i < source.length() && Character.isWhitespace(source.charAt(i))) {
			i++;
		}
		int value = 0;
		while (i < source.length()) {
			char c = source.charAt(i++);
			if (c < '0' || c > '9') {
				break;
			}
			value = value * 10 + c - '0';
		}
		return value;
	}

	private static String stripComments(final String source) {
		StringBuilder out = new StringBuilder(source.length());
		boolean line = false;
		boolean block = false;
		for (int i = 0; i < source.length(); ++i) {
			char c = source.charAt(i);
			char n = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
			if (line) {
				if (c == '\n') {
					line = false;
					out.append(c);
				}
			} else if (block) {
				if (c == '*' && n == '/') {
					block = false;
					i++;
				} else if (c == '\n') {
					out.append(c);
				}
			} else if (c == '/' && n == '/') {
				line = true;
				i++;
			} else if (c == '/' && n == '*') {
				block = true;
				i++;
			} else {
				out.append(c);
			}
		}
		return out.toString();
	}
}

package com.mojang.renderpearl.frontend.shaders;

import com.mojang.renderpearl.util.ShaderCompileException;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Eagler 26.4 browser shadow of SPIRVModule. In the browser the "spv" buffer holds preprocessed
 * GLSL text (see the shadow GlslCompiler), so reflection is done by parsing the GLSL after
 * evaluating its #if/#ifdef blocks.
 */
public class SPIRVModule implements SpvModule {
	public static final int RESOURCE_UNIFORM_BUFFER = 1;
	public static final int RESOURCE_SAMPLED_IMAGE = 5;
	public static final int RESOURCE_TEXEL_BUFFER = 7;
	public static final int RESOURCE_INPUT_ATTACHMENT = 10;

	private final String name;
	private final ByteBuffer spv;
	private final ShaderType type;
	private final String entryPoint;
	private final String source;
	private GlslReflection reflection;

	public SPIRVModule(final String name, final ByteBuffer spv, final ShaderType type, final String entryPoint) {
		this.name = name;
		this.spv = spv;
		this.type = type;
		this.entryPoint = entryPoint;
		ByteBuffer dup = spv.duplicate();
		byte[] bytes = new byte[dup.remaining()];
		dup.get(bytes);
		this.source = new String(bytes, StandardCharsets.UTF_8);
	}

	/** The preprocessed GLSL text (includes and #defines applied, #if blocks still present). */
	public String glslSource() {
		return this.source;
	}

	@Override
	public void close() {
	}

	@Override
	public String name() {
		return this.name;
	}

	@Override
	public ByteBuffer spv() {
		return this.spv;
	}

	@Override
	public ShaderType type() {
		return this.type;
	}

	@Override
	public String entryPoint() {
		return this.entryPoint;
	}

	@Override
	public SpvModule.Reflection reflect() throws ShaderCompileException {
		if (this.reflection == null) {
			this.reflection = new GlslReflection(GlslPreprocess.activeLines(this.source));
		}
		return this.reflection;
	}

	@Override
	public SpvModule.@Nullable Reflection getReflectionInfoIfAvailable() {
		return this.reflection;
	}

	record SimpleType(int baseType, int dimensions, int vectorSize) implements SpvModule.Reflection.Type {
		@Override
		public int arrayDimensions() {
			return 0;
		}

		@Override
		public int arrayLength(final int dimensionIndex) {
			return 0;
		}

		static SimpleType of(final String glslType) {
			String t = glslType.trim();
			int base = t.startsWith("u") ? 6 : t.startsWith("i") ? 7 : t.startsWith("b") ? 2 : 13;
			int vec = 1;
			Matcher m = Pattern.compile("(\\d)$").matcher(t);
			if (t.contains("vec") && m.find()) {
				vec = Integer.parseInt(m.group(1));
			} else if (t.startsWith("mat")) {
				vec = 4;
			}
			int dims = t.contains("Cube") ? 3 : t.contains("Buffer") ? 5 : t.contains("subpass") ? 6 : t.contains("sampler") ? 1 : 0;
			return new SimpleType(base, dims, vec);
		}
	}

	static final class Var implements SpvModule.Reflection.InterfaceVariable {
		private final String name;
		private final SimpleType type;
		private int location;
		private final boolean flat;

		Var(final String name, final SimpleType type, final int location, final boolean flat) {
			this.name = name;
			this.type = type;
			this.location = location;
			this.flat = flat;
		}

		@Override
		public String name() {
			return this.name;
		}

		@Override
		public SpvModule.Reflection.Type type() {
			return this.type;
		}

		@Override
		public int location() {
			return this.location;
		}

		@Override
		public void location(final int location) {
			this.location = location;
		}

		@Override
		public int decoration(final int decoration) {
			return decoration == 14 && this.flat ? 1 : 0;
		}
	}

	static final class Desc implements SpvModule.Reflection.Descriptor {
		private final String name;
		private final SimpleType type;
		private final int resourceType;
		private final int inputAttachmentIndex;
		private int set;
		private int binding;

		Desc(final String name, final SimpleType type, final int resourceType, final int inputAttachmentIndex) {
			this.name = name;
			this.type = type;
			this.resourceType = resourceType;
			this.inputAttachmentIndex = inputAttachmentIndex;
		}

		@Override
		public String name() {
			return this.name;
		}

		@Override
		public SpvModule.Reflection.Type type() {
			return this.type;
		}

		@Override
		public int resourceType() {
			return this.resourceType;
		}

		@Override
		public int descriptorSetIndex() {
			return this.set;
		}

		@Override
		public void descriptorSetIndex(final int index) {
			this.set = index;
		}

		@Override
		public int binding() {
			return this.binding;
		}

		@Override
		public void binding(final int location) {
			this.binding = location;
		}

		@Override
		public int inputAttachmentIndex() {
			return this.inputAttachmentIndex;
		}
	}

	static final class GlslReflection implements SpvModule.Reflection {
		private static final Pattern IO = Pattern.compile(
				"^\\s*(?:layout\\s*\\(([^)]*)\\)\\s*)?((?:flat|smooth|noperspective|centroid|highp|mediump|lowp)\\s+)*(in|out)\\s+(\\w+)\\s+(\\w+)\\s*(?:\\[[^]]*])?\\s*;");
		private static final Pattern BLOCK = Pattern.compile("^\\s*(?:layout\\s*\\(([^)]*)\\)\\s*)?uniform\\s+(\\w+)\\s*\\{?\\s*$");
		private static final Pattern OPAQUE = Pattern.compile(
				"^\\s*(?:layout\\s*\\(([^)]*)\\)\\s*)?uniform\\s+(?:highp\\s+|mediump\\s+|lowp\\s+)?(\\w*(?:sampler|subpassInput)\\w*)\\s+(\\w+)\\s*;");
		private static final Pattern LOCATION = Pattern.compile("location\\s*=\\s*(\\d+)");
		private static final Pattern ATTACHMENT = Pattern.compile("input_attachment_index\\s*=\\s*(\\d+)");

		private final List<SpvModule.Reflection.InterfaceVariable> inputs = new ArrayList<>();
		private final List<SpvModule.Reflection.InterfaceVariable> outputs = new ArrayList<>();
		private final List<SpvModule.Reflection.Descriptor> descriptors = new ArrayList<>();

		GlslReflection(final List<String> lines) {
			int depth = 0;
			for (String raw : lines) {
				String line = raw;
				String trimmed = line.trim();
				boolean maybeIo = trimmed.startsWith("layout") || trimmed.startsWith("in ") || trimmed.startsWith("out ")
						|| trimmed.startsWith("flat") || trimmed.startsWith("smooth") || trimmed.startsWith("noperspective")
						|| trimmed.startsWith("centroid") || trimmed.startsWith("uniform");
				if (depth == 0 && maybeIo) {
					Matcher io = IO.matcher(line);
					if (io.find()) {
						String layout = io.group(1);
						int location = -1;
						if (layout != null) {
							Matcher lm = LOCATION.matcher(layout);
							if (lm.find()) {
								location = Integer.parseInt(lm.group(1));
							}
						}
						boolean flat = io.group(2) != null && io.group(2).contains("flat");
						Var v = new Var(io.group(5), SimpleType.of(io.group(4)), location, flat);
						("in".equals(io.group(3)) ? this.inputs : this.outputs).add(v);
					} else {
						Matcher op = OPAQUE.matcher(line);
						if (op.find()) {
							String t = op.group(2);
							int attachment = -1;
							if (op.group(1) != null) {
								Matcher am = ATTACHMENT.matcher(op.group(1));
								if (am.find()) {
									attachment = Integer.parseInt(am.group(1));
								}
							}
							int res = t.contains("subpassInput") ? RESOURCE_INPUT_ATTACHMENT
									: t.contains("Buffer") ? RESOURCE_TEXEL_BUFFER : RESOURCE_SAMPLED_IMAGE;
							this.descriptors.add(new Desc(op.group(3), SimpleType.of(t), res, attachment));
						} else {
							Matcher bm = BLOCK.matcher(line);
							if (bm.find() && !line.contains(";")) {
								this.descriptors.add(new Desc(bm.group(2), new SimpleType(15, 0, 1), RESOURCE_UNIFORM_BUFFER, -1));
							}
						}
					}
				}
				for (int i = 0; i < line.length(); i++) {
					char c = line.charAt(i);
					if (c == '{') {
						depth++;
					} else if (c == '}') {
						depth--;
					}
				}
			}
		}

		@Override
		public List<SpvModule.Reflection.InterfaceVariable> inputs() {
			return this.inputs;
		}

		@Override
		public List<SpvModule.Reflection.InterfaceVariable> outputs() {
			return this.outputs;
		}

		@Override
		public List<SpvModule.Reflection.Descriptor> descriptors(final int resourceType) {
			List<SpvModule.Reflection.Descriptor> out = new ArrayList<>();
			for (SpvModule.Reflection.Descriptor d : this.descriptors) {
				if (d.resourceType() == resourceType) {
					out.add(d);
				}
			}
			return out;
		}

		@Override
		public List<SpvModule.Reflection.Descriptor> descriptors() {
			return this.descriptors;
		}

		@Override
		public List<SpvModule.Reflection.PushConstant> pushConstants() {
			return List.of();
		}
	}
}

package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Eagler 26.4 browser shadow of ShaderSource. The desktop version stores includes in native
 * shaderc structs; the browser keeps them as plain strings and never runs shaderc.
 */
public interface ShaderSource extends AutoCloseable {
	@Nullable String getShader(Identifier id, ShaderType type);

	ShaderSource.@Nullable CachedIncludeSource getInclude(Identifier id);

	@Override
	void close();

	record CachedIncludeSource(String sourceName, String content, boolean error) implements AutoCloseable {
		public static ShaderSource.CachedIncludeSource create(final Identifier id, final String source) {
			return new ShaderSource.CachedIncludeSource(id.toString(), source, false);
		}

		public static ShaderSource.CachedIncludeSource createError(final String message) {
			return new ShaderSource.CachedIncludeSource("", message, true);
		}

		@Override
		public void close() {
		}
	}
}

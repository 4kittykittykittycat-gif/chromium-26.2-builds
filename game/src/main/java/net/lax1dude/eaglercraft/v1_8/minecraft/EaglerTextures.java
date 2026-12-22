package net.lax1dude.eaglercraft.v1_8.minecraft;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * Eagler 26.4: DynamicTexture was removed. Runtime images (skins, capes, world icons) are now
 * uploaded as TextureResources and registered through an ExternalTextureProvider.
 */
public final class EaglerTextures {
	private static final Map<Identifier, TextureResources> TEXTURES = new HashMap<>();

	private EaglerTextures() {
	}

	public static void register(final Identifier id, final NativeImage image) {
		TextureResources texture = TextureResources.from2dImage(id::toString, image);
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
		TextureResources old = TEXTURES.put(id, texture);
		if (old != null) {
			old.close();
		}
	}

	public static void release(final Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
		TextureResources old = TEXTURES.remove(id);
		if (old != null) {
			old.close();
		}
	}
}

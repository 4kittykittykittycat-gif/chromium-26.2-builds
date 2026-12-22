package net.lunar.client.modules;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.Optional;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.ColorSetting;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * Time Changer, Motion Blur, Color Saturation and Glint Colorizer.
 * Motion Blur / Saturation use the post effects from the Dawn port (assets/minecraft/post_effect/lunar_*.json).
 */
public final class ShaderModules {
	private ShaderModules() {
	}

	/** Lunar's TIME_CHANGER: a fixed time of day on your screen only (hooks ClientClockManager). */
	public static final class TimeChanger extends Module {
		private final ModeSetting preset = add(new ModeSetting("preset", "Preset", "Noon", "Custom", "Sunrise", "Day", "Noon", "Sunset", "Night", "Midnight"));
		private final NumberSetting time = add(new NumberSetting("time", "Custom Time (ticks)", 6000, 0, 24000, 250));

		public TimeChanger() {
			super("TIME_CHANGER", "Time Changer", "Set a fixed time of day on your screen only.", ModuleCategory.VISUAL, false);
		}

		public long time() {
			switch (preset.get()) {
				case "Sunrise":
					return 23000L;
				case "Day":
					return 1000L;
				case "Noon":
					return 6000L;
				case "Sunset":
					return 12000L;
				case "Night":
					return 13000L;
				case "Midnight":
					return 18000L;
				default:
					return time.getInt();
			}
		}
	}

	/** Lunar's MOTION_BLUR: blends each frame with the last one. */
	public static final class MotionBlur extends Module {
		private final ModeSetting strength = add(new ModeSetting("strength", "Strength", "Medium", "Low", "Medium", "High", "Very High"));

		public MotionBlur() {
			super("MOTION_BLUR", "Motion Blur", "Blurs your view while you move (keep it low for PvP).", ModuleCategory.VISUAL, false);
		}

		public Identifier effect() {
			int level = strength.is("Low") ? 1 : strength.is("Medium") ? 2 : strength.is("High") ? 3 : 4;
			return Identifier.withDefaultNamespace("lunar_motion_blur_" + level);
		}
	}

	/** Lunar's COLOR_SATURATION: make the world more or less colourful. */
	public static final class ColorSaturation extends Module {
		private final ModeSetting level = add(new ModeSetting("level", "Saturation", "150%", "0%", "25%", "50%", "75%", "125%", "150%", "200%"));

		public ColorSaturation() {
			super("COLOR_SATURATION", "Color Saturation", "Make the world more or less colorful.", ModuleCategory.VISUAL, false);
		}

		public Identifier effect() {
			String pct = level.get().replace("%", "");
			return Identifier.withDefaultNamespace("lunar_saturation_" + pct);
		}
	}

	/** Lunar's GLINT_COLORIZER: recolours the enchantment glint by swapping in tinted glint textures. */
	public static final class GlintColorizer extends Module {
		private static final Identifier[] GLINTS = {ItemFeatureRenderer.ENCHANTED_GLINT_ITEM, ItemFeatureRenderer.ENCHANTED_GLINT_ARMOR};
		private final ColorSetting color = add(new ColorSetting("color", "Glint Color", 0xFFFF5555));
		private int applied;
		private boolean installed;

		public GlintColorizer() {
			super("GLINT_COLORIZER", "Glint Colorizer", "Change the color of the enchantment glint.", ModuleCategory.VISUAL, false);
		}

		@Override
		public void onTick() {
			int c = color.get();
			if (!installed || c != applied) {
				applied = c;
				installed = install(c);
			}
		}

		@Override
		protected void onDisable() {
			if (installed) {
				for (Identifier id : GLINTS) {
					mc.getTextureManager().release(id); // the vanilla glint reloads from resources on next use
				}
			}
			installed = false;
		}

		private boolean install(int argb) {
			float tr = ((argb >> 16) & 0xFF) / 255f;
			float tg = ((argb >> 8) & 0xFF) / 255f;
			float tb = (argb & 0xFF) / 255f;
			boolean any = false;
			for (Identifier id : GLINTS) {
				try {
					Optional<Resource> res = mc.getResourceManager().getResource(id);
					if (res.isEmpty()) {
						continue;
					}
					NativeImage img;
					try (InputStream in = res.get().open()) {
						img = NativeImage.read(in);
					}
					for (int y = 0; y < img.getHeight(); y++) {
						for (int x = 0; x < img.getWidth(); x++) {
							int p = img.getPixel(x, y);
							int a = (p >>> 24) & 0xFF;
							int r = (p >> 16) & 0xFF;
							int g = (p >> 8) & 0xFF;
							int b = p & 0xFF;
							float lum = Math.max(r, Math.max(g, b)) / 255f;
							int nr = Math.round(lum * tr * 255f);
							int ng = Math.round(lum * tg * 255f);
							int nb = Math.round(lum * tb * 255f);
							img.setPixel(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
						}
					}
					DynamicTexture tex = new DynamicTexture(() -> "Lunar glint", img);
					tex.setBlur(true);
					mc.getTextureManager().register(id, tex);
					any = true;
				} catch (Exception ignored) {
					// keep the vanilla glint if anything goes wrong
				}
			}
			return any;
		}
	}
}

package net.lunar.client.gui;

import java.util.HashMap;
import java.util.Map;
import net.lunar.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Feature icons from Lunar's own icon set (assets/lunar/icons/features/<id>-52x52.png). */
public final class LunarIcons {
	private static final Map<String, Identifier> CACHE = new HashMap<>();
	private static final Identifier MISSING = Identifier.fromNamespaceAndPath("lunar", "missing");

	public static final Identifier LOGO = Identifier.fromNamespaceAndPath("lunar", "logo/logo-branding-light-430x66.png");
	public static final Identifier COG = Identifier.fromNamespaceAndPath("lunar", "icons/settings/cog-16x16.png");
	public static final Identifier BACK = Identifier.fromNamespaceAndPath("lunar", "icons/settings/arrow-left-18x18.png");
	public static final Identifier RESET = Identifier.fromNamespaceAndPath("lunar", "icons/settings/reset-16x16.png");

	private LunarIcons() {
	}

	/** Lunar icon file names are the lowercase feature key; a few of ours map to differently named icons. */
	private static String iconName(String id) {
		switch (id) {
			case "LIGHTING":
				return "lighting";
			case "MOMENTUM":
				return "momentum";
			case "CAPES":
				return "cosmetics";
			default:
				return id.toLowerCase();
		}
	}

	public static Identifier forModule(Module m) {
		Identifier cached = CACHE.get(m.id());
		if (cached != null) {
			return cached == MISSING ? null : cached;
		}
		Identifier id = Identifier.fromNamespaceAndPath("lunar", "icons/features/" + iconName(m.id()) + "-52x52.png");
		boolean present;
		try {
			present = Minecraft.getInstance().getResourceManager().getResource(id).isPresent();
		} catch (Throwable t) {
			present = false;
		}
		CACHE.put(m.id(), present ? id : MISSING);
		return present ? id : null;
	}

	/** Draw a whole texture into a square. */
	public static void draw(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
		g.blit(tex, x, y, x + w, y + h, 0f, 1f, 0f, 1f);
	}
}

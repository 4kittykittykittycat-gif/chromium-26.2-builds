package net.lunar.client.cosmetics;

import java.util.Optional;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.ModeSetting;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Local cape cosmetic. No accounts or Lunar backend: the chosen Chromium cape is applied
 * to your own player on your screen only.
 */
public final class CapeModule extends Module {
	private static final String NONE = "None";

	private final ModeSetting cape = add(new ModeSetting("cape", "Cape", ChromiumCapes.NAMES[0], options()));
	private final PlayerSkin.Patch[] patches = new PlayerSkin.Patch[ChromiumCapes.IDS.length];

	public CapeModule() {
		super("CAPES", "Capes", "Wear a Chromium Client cape (shown on your player only).", ModuleCategory.COSMETICS, true);
	}

	private static String[] options() {
		String[] out = new String[ChromiumCapes.NAMES.length + 1];
		out[0] = NONE;
		System.arraycopy(ChromiumCapes.NAMES, 0, out, 1, ChromiumCapes.NAMES.length);
		return out;
	}

	private int selectedIndex() {
		String name = cape.get();
		for (int i = 0; i < ChromiumCapes.NAMES.length; i++) {
			if (ChromiumCapes.NAMES[i].equals(name)) {
				return i;
			}
		}
		return -1;
	}

	public PlayerSkin apply(PlayerSkin skin) {
		int i = selectedIndex();
		if (i < 0) {
			return skin;
		}
		PlayerSkin.Patch patch = patches[i];
		if (patch == null) {
			ClientAsset.ResourceTexture tex = new ClientAsset.ResourceTexture(
					Identifier.fromNamespaceAndPath("lunar", "cape/" + ChromiumCapes.IDS[i]));
			patch = PlayerSkin.Patch.create(Optional.empty(), Optional.of(tex), Optional.empty(), Optional.empty());
			patches[i] = patch;
		}
		return skin.with(patch);
	}
}

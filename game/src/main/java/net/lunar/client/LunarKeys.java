package net.lunar.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.resources.Identifier;

/**
 * Lunar's key bindings. They show up under their own "Lunar Client" category in Controls
 * and are saved in options.txt through the kit's mod key-mapping support.
 */
public final class LunarKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lunar", "lunar"));

	public final KeyMapping openMenu = new KeyMapping("key.lunar.menu", InputConstants.KEY_RSHIFT, CATEGORY);
	public final KeyMapping zoom = new KeyMapping("key.lunar.zoom", InputConstants.KEY_C, CATEGORY);
	public final KeyMapping hudEditor = new KeyMapping("key.lunar.hud_editor", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping freelook = new KeyMapping("key.lunar.freelook", InputConstants.KEY_LALT, CATEGORY);
	public final KeyMapping stopwatch = new KeyMapping("key.lunar.stopwatch", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping snaplook = new KeyMapping("key.lunar.snaplook", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping autoText1 = new KeyMapping("key.lunar.autotext1", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping autoText2 = new KeyMapping("key.lunar.autotext2", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping autoText3 = new KeyMapping("key.lunar.autotext3", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping lockSlot = new KeyMapping("key.lunar.lock_slot", InputConstants.KEY_K, CATEGORY);
	public final KeyMapping addWaypoint = new KeyMapping("key.lunar.add_waypoint", InputConstants.KEY_B, CATEGORY);
	public final KeyMapping placeMarker = new KeyMapping("key.lunar.place_marker", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping speclook = new KeyMapping("key.lunar.speclook", InputConstants.UNKNOWN.getValue(), CATEGORY);
	public final KeyMapping bindSlot = new KeyMapping("key.lunar.bind_slot", InputConstants.KEY_J, CATEGORY);

	void register(Options options) {
		List<KeyMapping> mappings = List.of(openMenu, zoom, hudEditor, freelook, stopwatch, snaplook, autoText1, autoText2, autoText3, lockSlot, addWaypoint, placeMarker, speclook, bindSlot);
		List<InputConstants.Key> saved = new ArrayList<>(mappings.size());
		for (KeyMapping m : mappings) {
			saved.add(options.eaglerResolveSavedKeyMapping(m.getName()));
		}
		options.eaglerRegisterKeyMappings(mappings, saved);
	}
}

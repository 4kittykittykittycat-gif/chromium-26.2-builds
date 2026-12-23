package eaglercraftonline;

import net.minecraft.client.Minecraft;

/** Called from Minecraft: everything the shared Eaglercraft Online code does on its own. */
public final class EaglercraftOnline {
	private EaglercraftOnline() {
	}

	private static boolean inWorld;

	/** Every client tick. */
	public static void tick() {
		EaglercraftOnlineAccounts.tick(); // account and skin from the launcher or the account screens
		ChromiumTag.tick(); // logo next to Chromium players' names
		WorldPicture.tick();
		Minecraft mc = Minecraft.getInstance();
		boolean world = mc.level != null && mc.isLocalServer();
		if (world != inWorld) {
			inWorld = world;
			EaglercraftOnlineNet.call("__eaglercraftOnlineInWorld", world ? "1" : ""); // closing the tab asks first
		}
		if (mc.level == null && mc.gui.screen() != null && !(mc.gui.screen() instanceof RegionsScreen)
				&& "1".equals(EaglercraftOnlineNet.call("__eaglercraftOnlineTakeWantRegions", ""))) {
			mc.gui.setScreen(new RegionsScreen(mc.gui.screen()));
		}
	}

	/** Every frame. */
	public static void frame() {
		RealmHost.frame();
	}
}

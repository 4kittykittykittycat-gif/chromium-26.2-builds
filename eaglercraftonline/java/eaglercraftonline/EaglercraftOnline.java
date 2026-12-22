package eaglercraftonline;

import net.minecraft.client.Minecraft;

/** Called from Minecraft: everything the shared Eaglercraft Online code does on its own. */
public final class EaglercraftOnline {
	private EaglercraftOnline() {
	}

	/** Every client tick. */
	public static void tick() {
		EaglercraftOnlineAccounts.tick(); // account and skin from the launcher or the account screens
		ChromiumTag.tick(); // logo next to Chromium players' names
		WorldPicture.tick();
		Minecraft mc = Minecraft.getInstance();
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

package eaglercraftonline;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;
import net.lax1dude.eaglercraft.v1_8.sp.gui.EaglerCreateWorldSelectionScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Called from Minecraft: everything the shared Eaglercraft Online code does on its own. */
public final class EaglercraftOnline {
	private EaglercraftOnline() {
	}

	private static boolean inWorld, holdsWorld;
	private static int storageTicks, mouseTicks;
	private static boolean mouseHint;

	/** The integrated server starts on this world: other tabs can't open it until we leave it. */
	public static void worldOpened(String levelId) {
		holdsWorld = true;
		EaglercraftOnlineNet.call("__eaglercraftOnlineHoldWorld", levelId);
	}

	public static boolean openInOtherTab(String levelId) {
		return "1".equals(EaglercraftOnlineNet.call("__eaglercraftOnlineWorldTaken", levelId));
	}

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
		if (holdsWorld && mc.level == null && (mc.gui.screen() instanceof TitleScreen || mc.gui.screen() instanceof SelectWorldScreen)) {
			holdsWorld = false;
			EaglercraftOnlineNet.call("__eaglercraftOnlineHoldWorld", "");
		}
		if (mc.level == null && (mc.gui.screen() instanceof SelectWorldScreen || mc.gui.screen() instanceof EaglerCreateWorldSelectionScreen)
				&& "1".equals(EaglercraftOnlineNet.call("__eaglercraftOnlineStorage", "blocked"))) {
			Screen back = mc.gui.screen();
			mc.gui.setScreen(new AlertScreen(() -> mc.gui.setScreen(back), Component.literal("Worlds can't be saved here"),
					Component.literal("Your browser blocks storage for this page, so worlds and settings are gone when you close the tab. Use a normal window, or allow cookies and site data."), CommonComponents.GUI_CONTINUE, true));
		}
		// the browser only gives the mouse after a click (for example after a server's resource pack has loaded): say so
		boolean wantsMouse = mc.level != null && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null
				&& PlatformInput.mouseGrabSupported() && !PlatformInput.isTouchClient() && !PlatformInput.isMouseGrabbed();
		mouseTicks = wantsMouse ? mouseTicks + 1 : 0;
		boolean hint = mouseTicks > 15;
		if (hint != mouseHint) {
			mouseHint = hint;
			EaglercraftOnlineNet.call("__eaglercraftOnlineMouseHint", hint ? "1" : "");
		}
		if (world && ++storageTicks >= 200) {
			storageTicks = 0;
			if (mc.player != null && "1".equals(EaglercraftOnlineNet.call("__eaglercraftOnlineStorage", "full"))) {
				mc.player.sendSystemMessage(Component.literal("Your browser's storage is almost full. Save and quit, export your worlds (Backup > Export EPK File), then delete old ones.").withStyle(ChatFormatting.RED));
			}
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

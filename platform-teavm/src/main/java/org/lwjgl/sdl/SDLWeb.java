package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformApplication;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformRuntime;
import net.lax1dude.eaglercraft.v1_8.minecraft.SdlInputMap;

/**
 * Eagler 26.4: behaviour behind the browser SDL3 emulation. Keyboard and mouse input reach
 * Minecraft through the Eaglercraft input pump (KeyboardHandler/MouseHandler), so the SDL event
 * queue only carries window events (resize, focus) synthesized from the canvas state.
 */
public final class SDLWeb {
	private static final int SDL_EVENT_WINDOW_RESIZED = 518;
	private static final int SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED = 519;
	private static final int SDL_EVENT_WINDOW_FOCUS_GAINED = 526;
	private static final int SDL_EVENT_WINDOW_FOCUS_LOST = 527;

	private static int lastWidth = -1;
	private static int lastHeight = -1;
	private static int lastFocus = -1;
	private static final java.util.ArrayDeque<int[]> pending = new java.util.ArrayDeque<>();
	private static final ByteBuffer keyboardState = ByteBuffer.allocate(512);

	private SDLWeb() {
	}

	public static int canvasWidth() {
		return PlatformRuntime.canvas != null ? Math.max(1, PlatformRuntime.canvas.getWidth()) : 854;
	}

	public static int canvasHeight() {
		return PlatformRuntime.canvas != null ? Math.max(1, PlatformRuntime.canvas.getHeight()) : 480;
	}

	public static int screenWidth() {
		return Math.max(canvasWidth(), PlatformInput.getWindowWidth());
	}

	public static int screenHeight() {
		return Math.max(canvasHeight(), PlatformInput.getWindowHeight());
	}

	public static SDL_DisplayMode displayMode() {
		return new SDL_DisplayMode().displayID(1).w(screenWidth()).h(screenHeight()).refresh_rate(60.0f);
	}

	public static long windowFlags() {
		long flags = 0x20L; // SDL_WINDOW_RESIZABLE
		if (PlatformInput.isFullscreen()) {
			flags |= 0x1L;
		}
		if (PlatformInput.getWindowFocused()) {
			flags |= 0x200L | 0x400L; // INPUT_FOCUS | MOUSE_FOCUS
		}
		return flags;
	}

	public static void setFullscreen(final boolean fullscreen) {
		if (fullscreen != PlatformInput.isFullscreen()) {
			PlatformInput.toggleFullscreen();
		}
	}

	private static void queueWindowChanges() {
		int w = canvasWidth();
		int h = canvasHeight();
		if (w != lastWidth || h != lastHeight) {
			lastWidth = w;
			lastHeight = h;
			pending.add(new int[] { SDL_EVENT_WINDOW_RESIZED, w, h });
			pending.add(new int[] { SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED, w, h });
		}
		int focus = PlatformInput.getWindowFocused() ? 1 : 0;
		if (focus != lastFocus) {
			lastFocus = focus;
			pending.add(new int[] { focus == 1 ? SDL_EVENT_WINDOW_FOCUS_GAINED : SDL_EVENT_WINDOW_FOCUS_LOST, 0, 0 });
		}
	}

	public static boolean pollEvent(final SDL_Event event) {
		if (pending.isEmpty()) {
			queueWindowChanges();
		}
		int[] next = pending.poll();
		if (next == null) {
			return false;
		}
		if (event != null) {
			event.type(next[0]);
			event.window().type(next[0]).data1(next[1]).data2(next[2]);
		}
		return true;
	}

	public static ByteBuffer keyboardState() {
		for (int i = 0; i < 512; i++) {
			keyboardState.put(i, (byte) 0);
		}
		for (int glfw = 32; glfw <= 348; glfw++) {
			int eagler = KeyboardConstants.getEaglerKeyFromGLFW(glfw);
			if (eagler != KeyboardConstants.KEY_NONE && PlatformInput.keyboardIsKeyDown(eagler)) {
				int sc = SdlInputMap.scancode(glfw);
				if (sc > 0 && sc < 512) {
					keyboardState.put(sc, (byte) 1);
				}
			}
		}
		return keyboardState;
	}

	private static boolean glfwDown(final int glfw) {
		int eagler = KeyboardConstants.getEaglerKeyFromGLFW(glfw);
		return eagler != KeyboardConstants.KEY_NONE && PlatformInput.keyboardIsKeyDown(eagler);
	}

	public static short modState() {
		int mods = 0;
		if (glfwDown(340)) {
			mods |= 0x1;
		}
		if (glfwDown(344)) {
			mods |= 0x2;
		}
		if (glfwDown(341)) {
			mods |= 0x40;
		}
		if (glfwDown(345)) {
			mods |= 0x80;
		}
		if (glfwDown(342)) {
			mods |= 0x100;
		}
		if (glfwDown(346)) {
			mods |= 0x200;
		}
		if (glfwDown(343)) {
			mods |= 0x400;
		}
		if (glfwDown(347)) {
			mods |= 0x800;
		}
		return (short) mods;
	}

	private static final String PUNCT_SCANCODES = "-=[]\\#;'`,./"; // scancodes 45..56

	public static int keyFromScancode(final int scancode) {
		if (scancode >= 4 && scancode <= 29) {
			return 'a' + (scancode - 4);
		}
		if (scancode >= 30 && scancode <= 38) {
			return '1' + (scancode - 30);
		}
		switch (scancode) {
			case 39:
				return '0';
			case 40:
				return '\r';
			case 41:
				return 27;
			case 42:
				return 8;
			case 43:
				return '\t';
			case 44:
				return ' ';
			default:
				break;
		}
		if (scancode >= 45 && scancode <= 56) {
			return PUNCT_SCANCODES.charAt(scancode - 45);
		}
		return scancode | 0x40000000;
	}

	public static String keyName(final int keycode) {
		if ((keycode & 0x40000000) == 0 && keycode > 32 && keycode < 127) {
			return String.valueOf((char) Character.toUpperCase(keycode));
		}
		return "";
	}

	public static String getClipboard() {
		String s = PlatformApplication.getClipboard();
		return s == null ? "" : s;
	}

	public static void setClipboard(final String text) {
		PlatformApplication.setClipboard(text);
	}

	public static void openURL(final String url) {
		PlatformApplication.openLink(url);
	}

	public static int mouseState(final FloatBuffer x, final FloatBuffer y) {
		if (x != null) {
			x.put(x.position(), PlatformInput.mouseGetX());
		}
		if (y != null) {
			y.put(y.position(), PlatformInput.getWindowHeight() - PlatformInput.mouseGetY());
		}
		int buttons = 0;
		if (PlatformInput.mouseIsButtonDown(0)) {
			buttons |= 1;
		}
		if (PlatformInput.mouseIsButtonDown(2)) {
			buttons |= 2;
		}
		if (PlatformInput.mouseIsButtonDown(1)) {
			buttons |= 4;
		}
		return buttons;
	}

	public static void setRelativeMouse(final long window, final boolean relative) {
		PlatformInput.mouseSetGrabbed(relative);
	}
}

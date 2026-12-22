package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLKeyboard {
	public static java.nio.ByteBuffer SDL_GetKeyboardState() { return SDLWeb.keyboardState(); }
	public static short SDL_GetModState() { return SDLWeb.modState(); }
	public static int SDL_GetKeyFromScancode(int p0, short p1, boolean p2) { return SDLWeb.keyFromScancode(p0); }
	public static java.lang.String SDL_GetKeyName(int p0) { return SDLWeb.keyName(p0); }
	public static boolean SDL_StartTextInput(long p0) { return true; }
	public static boolean SDL_StopTextInput(long p0) { return true; }
	public static boolean SDL_ClearComposition(long p0) { return true; }
	public static boolean SDL_SetTextInputArea(long p0, SDL_Rect.Buffer p1, int p2) { return true; }
}

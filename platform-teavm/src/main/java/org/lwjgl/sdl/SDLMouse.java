package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLMouse {
	public static int SDL_GetMouseState(java.nio.FloatBuffer p0, java.nio.FloatBuffer p1) { return SDLWeb.mouseState(p0, p1); }
	public static int SDL_GetGlobalMouseState(java.nio.FloatBuffer p0, java.nio.FloatBuffer p1) { return SDLWeb.mouseState(p0, p1); }
	public static void SDL_WarpMouseInWindow(long p0, float p1, float p2) {  }
	public static boolean SDL_SetWindowRelativeMouseMode(long p0, boolean p1) { SDLWeb.setRelativeMouse(p0, p1); return true; }
	public static long SDL_CreateSystemCursor(int p0) { return 0; }
	public static boolean SDL_SetCursor(long p0) { return true; }
	public static long SDL_GetDefaultCursor() { return 0; }
	public static boolean SDL_ShowCursor() { return true; }
	public static boolean SDL_HideCursor() { return true; }
}

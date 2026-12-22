package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLVideo {
	public static java.lang.String SDL_GetCurrentVideoDriver() { return "eaglercraft"; }
	public static java.nio.IntBuffer SDL_GetDisplays() { java.nio.IntBuffer b = java.nio.IntBuffer.allocate(1); b.put(0, 1); return b; }
	public static int SDL_GetPrimaryDisplay() { return 1; }
	public static java.lang.String SDL_GetDisplayName(int p0) { return "Browser"; }
	public static boolean SDL_GetDisplayBounds(int p0, SDL_Rect p1) { p0 = 0; p1.x(0).y(0).w(SDLWeb.screenWidth()).h(SDLWeb.screenHeight()); return true; }
	public static org.lwjgl.PointerBuffer SDL_GetFullscreenDisplayModes(int p0) { return null; }
	public static boolean SDL_GetClosestFullscreenDisplayMode(int p0, int p1, int p2, float p3, boolean p4, SDL_DisplayMode p5) { p5.displayID(1).w(SDLWeb.screenWidth()).h(SDLWeb.screenHeight()).refresh_rate(60.0f); return true; }
	public static SDL_DisplayMode SDL_GetDesktopDisplayMode(int p0) { return SDLWeb.displayMode(); }
	public static SDL_DisplayMode SDL_GetCurrentDisplayMode(int p0) { return SDLWeb.displayMode(); }
	public static int SDL_GetDisplayForWindow(long p0) { return 1; }
	public static float SDL_GetWindowPixelDensity(long p0) { return 1.0f; }
	public static boolean SDL_SetWindowFullscreenMode(long p0, SDL_DisplayMode p1) { return true; }
	public static SDL_DisplayMode SDL_GetWindowFullscreenMode(long p0) { return null; }
	public static long SDL_GetWindowFlags(long p0) { return SDLWeb.windowFlags(); }
	public static boolean SDL_SetWindowTitle(long p0, java.nio.ByteBuffer p1) { return true; }
	public static boolean SDL_SetWindowTitle(long p0, java.lang.CharSequence p1) { return true; }
	public static boolean SDL_SetWindowIcon(long p0, SDL_Surface p1) { return true; }
	public static boolean SDL_SetWindowPosition(long p0, int p1, int p2) { return true; }
	public static boolean SDL_GetWindowPosition(long p0, java.nio.IntBuffer p1, java.nio.IntBuffer p2) { if (p1 != null) p1.put(p1.position(), 0); if (p2 != null) p2.put(p2.position(), 0); return true; }
	public static boolean SDL_SetWindowSize(long p0, int p1, int p2) { return true; }
	public static boolean SDL_GetWindowSizeInPixels(long p0, java.nio.IntBuffer p1, java.nio.IntBuffer p2) { if (p1 != null) p1.put(p1.position(), SDLWeb.canvasWidth()); if (p2 != null) p2.put(p2.position(), SDLWeb.canvasHeight()); return true; }
	public static boolean SDL_SetWindowMinimumSize(long p0, int p1, int p2) { return true; }
	public static boolean SDL_SetWindowMaximumSize(long p0, int p1, int p2) { return true; }
	public static boolean SDL_SetWindowBordered(long p0, boolean p1) { return true; }
	public static boolean SDL_ShowWindow(long p0) { return true; }
	public static boolean SDL_RestoreWindow(long p0) { return true; }
	public static boolean SDL_SetWindowFullscreen(long p0, boolean p1) { SDLWeb.setFullscreen(p1); return true; }
	public static boolean SDL_SyncWindow(long p0) { return true; }
	public static boolean SDL_SetWindowMouseGrab(long p0, boolean p1) { return true; }
	public static void SDL_DestroyWindow(long p0) {  }
}

package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLEvents {
	public static void SDL_PumpEvents() {  }
	public static void SDL_FlushEvents(int p0, int p1) {  }
	public static boolean SDL_PollEvent(SDL_Event p0) { return SDLWeb.pollEvent(p0); }
	public static long SDL_GetWindowFromEvent(SDL_Event p0) { return 1L; }
}

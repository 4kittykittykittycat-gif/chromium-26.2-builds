package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLMisc {
	public static boolean SDL_OpenURL(java.nio.ByteBuffer p0) { SDLWeb.openURL(org.lwjgl.system.MemoryUtil.memUTF8(p0)); return true; }
	public static boolean SDL_OpenURL(java.lang.CharSequence p0) { SDLWeb.openURL(p0.toString()); return true; }
}

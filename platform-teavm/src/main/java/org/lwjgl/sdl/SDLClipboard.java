package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDLClipboard {
	public static boolean SDL_SetClipboardText(java.nio.ByteBuffer p0) { SDLWeb.setClipboard(org.lwjgl.system.MemoryUtil.memUTF8(p0)); return true; }
	public static boolean SDL_SetClipboardText(java.lang.CharSequence p0) { SDLWeb.setClipboard(p0 == null ? "" : p0.toString()); return true; }
	public static java.lang.String SDL_GetClipboardText() { return SDLWeb.getClipboard(); }
}

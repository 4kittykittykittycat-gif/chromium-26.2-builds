package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_ClipboardEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public boolean owner() { Object v = this.__f.get("owner"); return v == null ? false : (Boolean) v; }
	public SDL_ClipboardEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_ClipboardEvent owner(boolean p0) { this.__f.put("owner", p0); return this; }
	public SDL_ClipboardEvent set(int p0, long p1, boolean p2, int p3, org.lwjgl.PointerBuffer p4) { return this; }
	public SDL_ClipboardEvent set(SDL_ClipboardEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_ClipboardEvent malloc() { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent calloc() { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent create() { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent create(long p0) { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent.Buffer malloc(int p0) { return new SDL_ClipboardEvent.Buffer(); }
	public static SDL_ClipboardEvent.Buffer calloc(int p0) { return new SDL_ClipboardEvent.Buffer(); }
	public static SDL_ClipboardEvent.Buffer create(int p0) { return new SDL_ClipboardEvent.Buffer(); }
	public static SDL_ClipboardEvent.Buffer create(long p0, int p1) { return new SDL_ClipboardEvent.Buffer(); }
	public static SDL_ClipboardEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_ClipboardEvent(); }
	public static SDL_ClipboardEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_ClipboardEvent.Buffer(); }
	public static SDL_ClipboardEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_ClipboardEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_ClipboardEvent, SDL_ClipboardEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_ClipboardEvent create() { return new SDL_ClipboardEvent(); }
		public int type() { return 0; }
		public boolean owner() { return false; }
		public SDL_ClipboardEvent.Buffer type(int p0) { return this; }
		public SDL_ClipboardEvent.Buffer owner(boolean p0) { return this; }
	}
}

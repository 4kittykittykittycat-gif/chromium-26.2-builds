package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_CommonEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public SDL_CommonEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_CommonEvent set(int p0, long p1) { return this; }
	public SDL_CommonEvent set(SDL_CommonEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_CommonEvent malloc() { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent calloc() { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent create() { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent create(long p0) { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent.Buffer malloc(int p0) { return new SDL_CommonEvent.Buffer(); }
	public static SDL_CommonEvent.Buffer calloc(int p0) { return new SDL_CommonEvent.Buffer(); }
	public static SDL_CommonEvent.Buffer create(int p0) { return new SDL_CommonEvent.Buffer(); }
	public static SDL_CommonEvent.Buffer create(long p0, int p1) { return new SDL_CommonEvent.Buffer(); }
	public static SDL_CommonEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_CommonEvent(); }
	public static SDL_CommonEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_CommonEvent.Buffer(); }
	public static SDL_CommonEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_CommonEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_CommonEvent, SDL_CommonEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_CommonEvent create() { return new SDL_CommonEvent(); }
		public int type() { return 0; }
		public SDL_CommonEvent.Buffer type(int p0) { return this; }
	}
}

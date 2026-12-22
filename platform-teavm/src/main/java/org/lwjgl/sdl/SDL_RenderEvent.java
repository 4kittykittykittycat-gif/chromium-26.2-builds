package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_RenderEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public SDL_RenderEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_RenderEvent set(int p0, long p1, int p2) { return this; }
	public SDL_RenderEvent set(SDL_RenderEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_RenderEvent malloc() { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent calloc() { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent create() { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent create(long p0) { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent.Buffer malloc(int p0) { return new SDL_RenderEvent.Buffer(); }
	public static SDL_RenderEvent.Buffer calloc(int p0) { return new SDL_RenderEvent.Buffer(); }
	public static SDL_RenderEvent.Buffer create(int p0) { return new SDL_RenderEvent.Buffer(); }
	public static SDL_RenderEvent.Buffer create(long p0, int p1) { return new SDL_RenderEvent.Buffer(); }
	public static SDL_RenderEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_RenderEvent(); }
	public static SDL_RenderEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_RenderEvent.Buffer(); }
	public static SDL_RenderEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_RenderEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_RenderEvent, SDL_RenderEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_RenderEvent create() { return new SDL_RenderEvent(); }
		public int type() { return 0; }
		public SDL_RenderEvent.Buffer type(int p0) { return this; }
	}
}

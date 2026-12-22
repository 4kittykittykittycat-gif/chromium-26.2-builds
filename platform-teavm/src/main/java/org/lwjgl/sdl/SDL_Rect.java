package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_Rect extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int Y = 0;
	public int x() { Object v = this.__f.get("x"); return v == null ? 0 : (Integer) v; }
	public int y() { Object v = this.__f.get("y"); return v == null ? 0 : (Integer) v; }
	public int w() { Object v = this.__f.get("w"); return v == null ? 0 : (Integer) v; }
	public int h() { Object v = this.__f.get("h"); return v == null ? 0 : (Integer) v; }
	public SDL_Rect x(int p0) { this.__f.put("x", p0); return this; }
	public SDL_Rect y(int p0) { this.__f.put("y", p0); return this; }
	public SDL_Rect w(int p0) { this.__f.put("w", p0); return this; }
	public SDL_Rect h(int p0) { this.__f.put("h", p0); return this; }
	public SDL_Rect set(int p0, int p1, int p2, int p3) { return this; }
	public SDL_Rect set(SDL_Rect p0) { this.__f.put("set", p0); return this; }
	public static SDL_Rect malloc() { return new SDL_Rect(); }
	public static SDL_Rect calloc() { return new SDL_Rect(); }
	public static SDL_Rect create() { return new SDL_Rect(); }
	public static SDL_Rect create(long p0) { return new SDL_Rect(); }
	public static SDL_Rect.Buffer malloc(int p0) { return new SDL_Rect.Buffer(); }
	public static SDL_Rect.Buffer calloc(int p0) { return new SDL_Rect.Buffer(); }
	public static SDL_Rect.Buffer create(int p0) { return new SDL_Rect.Buffer(); }
	public static SDL_Rect.Buffer create(long p0, int p1) { return new SDL_Rect.Buffer(); }
	public static SDL_Rect malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Rect(); }
	public static SDL_Rect calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Rect(); }
	public static SDL_Rect.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Rect.Buffer(); }
	public static SDL_Rect.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Rect.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_Rect, SDL_Rect.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_Rect create() { return new SDL_Rect(); }
		public int x() { return 0; }
		public int y() { return 0; }
		public int w() { return 0; }
		public int h() { return 0; }
		public SDL_Rect.Buffer x(int p0) { return this; }
		public SDL_Rect.Buffer y(int p0) { return this; }
		public SDL_Rect.Buffer w(int p0) { return this; }
		public SDL_Rect.Buffer h(int p0) { return this; }
	}
}

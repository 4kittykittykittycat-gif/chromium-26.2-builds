package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_Surface extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int flags() { Object v = this.__f.get("flags"); return v == null ? 0 : (Integer) v; }
	public int format() { Object v = this.__f.get("format"); return v == null ? 0 : (Integer) v; }
	public int w() { Object v = this.__f.get("w"); return v == null ? 0 : (Integer) v; }
	public int h() { Object v = this.__f.get("h"); return v == null ? 0 : (Integer) v; }
	public int pitch() { Object v = this.__f.get("pitch"); return v == null ? 0 : (Integer) v; }
	public java.nio.ByteBuffer pixels() { return (java.nio.ByteBuffer) this.__f.get("pixels"); }
	public SDL_Surface flags(int p0) { this.__f.put("flags", p0); return this; }
	public SDL_Surface format(int p0) { this.__f.put("format", p0); return this; }
	public SDL_Surface w(int p0) { this.__f.put("w", p0); return this; }
	public SDL_Surface h(int p0) { this.__f.put("h", p0); return this; }
	public SDL_Surface pitch(int p0) { this.__f.put("pitch", p0); return this; }
	public SDL_Surface pixels(java.nio.ByteBuffer p0) { this.__f.put("pixels", p0); return this; }
	public SDL_Surface set(int p0, int p1, int p2, int p3, int p4, java.nio.ByteBuffer p5, int p6) { return this; }
	public SDL_Surface set(SDL_Surface p0) { this.__f.put("set", p0); return this; }
	public static SDL_Surface malloc() { return new SDL_Surface(); }
	public static SDL_Surface calloc() { return new SDL_Surface(); }
	public static SDL_Surface create() { return new SDL_Surface(); }
	public static SDL_Surface create(long p0) { return new SDL_Surface(); }
	public static SDL_Surface.Buffer malloc(int p0) { return new SDL_Surface.Buffer(); }
	public static SDL_Surface.Buffer calloc(int p0) { return new SDL_Surface.Buffer(); }
	public static SDL_Surface.Buffer create(int p0) { return new SDL_Surface.Buffer(); }
	public static SDL_Surface.Buffer create(long p0, int p1) { return new SDL_Surface.Buffer(); }
	public static SDL_Surface malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Surface(); }
	public static SDL_Surface calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Surface(); }
	public static SDL_Surface.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Surface.Buffer(); }
	public static SDL_Surface.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Surface.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_Surface, SDL_Surface.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_Surface create() { return new SDL_Surface(); }
		public int flags() { return 0; }
		public int format() { return 0; }
		public int w() { return 0; }
		public int h() { return 0; }
		public int pitch() { return 0; }
		public java.nio.ByteBuffer pixels() { return null; }
		public SDL_Surface.Buffer flags(int p0) { return this; }
		public SDL_Surface.Buffer format(int p0) { return this; }
		public SDL_Surface.Buffer w(int p0) { return this; }
		public SDL_Surface.Buffer h(int p0) { return this; }
		public SDL_Surface.Buffer pitch(int p0) { return this; }
		public SDL_Surface.Buffer pixels(java.nio.ByteBuffer p0) { return this; }
	}
}

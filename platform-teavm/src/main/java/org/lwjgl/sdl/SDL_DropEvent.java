package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_DropEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int Y = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public float x() { Object v = this.__f.get("x"); return v == null ? 0f : (Float) v; }
	public float y() { Object v = this.__f.get("y"); return v == null ? 0f : (Float) v; }
	public java.nio.ByteBuffer data() { return (java.nio.ByteBuffer) this.__f.get("data"); }
	public java.lang.String dataString() { return (java.lang.String) this.__f.get("dataString"); }
	public SDL_DropEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_DropEvent x(float p0) { this.__f.put("x", p0); return this; }
	public SDL_DropEvent y(float p0) { this.__f.put("y", p0); return this; }
	public SDL_DropEvent data(java.nio.ByteBuffer p0) { this.__f.put("data", p0); return this; }
	public SDL_DropEvent set(int p0, long p1, int p2, float p3, float p4, java.nio.ByteBuffer p5, java.nio.ByteBuffer p6) { return this; }
	public SDL_DropEvent set(SDL_DropEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_DropEvent malloc() { return new SDL_DropEvent(); }
	public static SDL_DropEvent calloc() { return new SDL_DropEvent(); }
	public static SDL_DropEvent create() { return new SDL_DropEvent(); }
	public static SDL_DropEvent create(long p0) { return new SDL_DropEvent(); }
	public static SDL_DropEvent.Buffer malloc(int p0) { return new SDL_DropEvent.Buffer(); }
	public static SDL_DropEvent.Buffer calloc(int p0) { return new SDL_DropEvent.Buffer(); }
	public static SDL_DropEvent.Buffer create(int p0) { return new SDL_DropEvent.Buffer(); }
	public static SDL_DropEvent.Buffer create(long p0, int p1) { return new SDL_DropEvent.Buffer(); }
	public static SDL_DropEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_DropEvent(); }
	public static SDL_DropEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_DropEvent(); }
	public static SDL_DropEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_DropEvent.Buffer(); }
	public static SDL_DropEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_DropEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_DropEvent, SDL_DropEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_DropEvent create() { return new SDL_DropEvent(); }
		public int type() { return 0; }
		public float x() { return 0; }
		public float y() { return 0; }
		public java.nio.ByteBuffer data() { return null; }
		public java.lang.String dataString() { return null; }
		public SDL_DropEvent.Buffer type(int p0) { return this; }
		public SDL_DropEvent.Buffer x(float p0) { return this; }
		public SDL_DropEvent.Buffer y(float p0) { return this; }
		public SDL_DropEvent.Buffer data(java.nio.ByteBuffer p0) { return this; }
	}
}

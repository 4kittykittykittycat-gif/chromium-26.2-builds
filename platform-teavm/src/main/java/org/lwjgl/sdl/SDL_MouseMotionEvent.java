package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_MouseMotionEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int Y = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int which() { Object v = this.__f.get("which"); return v == null ? 0 : (Integer) v; }
	public int state() { Object v = this.__f.get("state"); return v == null ? 0 : (Integer) v; }
	public float x() { Object v = this.__f.get("x"); return v == null ? 0f : (Float) v; }
	public float y() { Object v = this.__f.get("y"); return v == null ? 0f : (Float) v; }
	public float xrel() { Object v = this.__f.get("xrel"); return v == null ? 0f : (Float) v; }
	public float yrel() { Object v = this.__f.get("yrel"); return v == null ? 0f : (Float) v; }
	public SDL_MouseMotionEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_MouseMotionEvent which(int p0) { this.__f.put("which", p0); return this; }
	public SDL_MouseMotionEvent state(int p0) { this.__f.put("state", p0); return this; }
	public SDL_MouseMotionEvent x(float p0) { this.__f.put("x", p0); return this; }
	public SDL_MouseMotionEvent y(float p0) { this.__f.put("y", p0); return this; }
	public SDL_MouseMotionEvent xrel(float p0) { this.__f.put("xrel", p0); return this; }
	public SDL_MouseMotionEvent yrel(float p0) { this.__f.put("yrel", p0); return this; }
	public SDL_MouseMotionEvent set(int p0, long p1, int p2, int p3, int p4, float p5, float p6, float p7, float p8) { return this; }
	public SDL_MouseMotionEvent set(SDL_MouseMotionEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_MouseMotionEvent malloc() { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent calloc() { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent create() { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent create(long p0) { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent.Buffer malloc(int p0) { return new SDL_MouseMotionEvent.Buffer(); }
	public static SDL_MouseMotionEvent.Buffer calloc(int p0) { return new SDL_MouseMotionEvent.Buffer(); }
	public static SDL_MouseMotionEvent.Buffer create(int p0) { return new SDL_MouseMotionEvent.Buffer(); }
	public static SDL_MouseMotionEvent.Buffer create(long p0, int p1) { return new SDL_MouseMotionEvent.Buffer(); }
	public static SDL_MouseMotionEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseMotionEvent(); }
	public static SDL_MouseMotionEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseMotionEvent.Buffer(); }
	public static SDL_MouseMotionEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseMotionEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_MouseMotionEvent, SDL_MouseMotionEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_MouseMotionEvent create() { return new SDL_MouseMotionEvent(); }
		public int type() { return 0; }
		public int which() { return 0; }
		public int state() { return 0; }
		public float x() { return 0; }
		public float y() { return 0; }
		public float xrel() { return 0; }
		public float yrel() { return 0; }
		public SDL_MouseMotionEvent.Buffer type(int p0) { return this; }
		public SDL_MouseMotionEvent.Buffer which(int p0) { return this; }
		public SDL_MouseMotionEvent.Buffer state(int p0) { return this; }
		public SDL_MouseMotionEvent.Buffer x(float p0) { return this; }
		public SDL_MouseMotionEvent.Buffer y(float p0) { return this; }
		public SDL_MouseMotionEvent.Buffer xrel(float p0) { return this; }
		public SDL_MouseMotionEvent.Buffer yrel(float p0) { return this; }
	}
}

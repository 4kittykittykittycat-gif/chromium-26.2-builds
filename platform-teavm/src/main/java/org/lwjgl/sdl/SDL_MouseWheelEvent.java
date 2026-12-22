package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_MouseWheelEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int Y = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int which() { Object v = this.__f.get("which"); return v == null ? 0 : (Integer) v; }
	public float x() { Object v = this.__f.get("x"); return v == null ? 0f : (Float) v; }
	public float y() { Object v = this.__f.get("y"); return v == null ? 0f : (Float) v; }
	public int direction() { Object v = this.__f.get("direction"); return v == null ? 0 : (Integer) v; }
	public SDL_MouseWheelEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_MouseWheelEvent which(int p0) { this.__f.put("which", p0); return this; }
	public SDL_MouseWheelEvent x(float p0) { this.__f.put("x", p0); return this; }
	public SDL_MouseWheelEvent y(float p0) { this.__f.put("y", p0); return this; }
	public SDL_MouseWheelEvent direction(int p0) { this.__f.put("direction", p0); return this; }
	public SDL_MouseWheelEvent set(int p0, long p1, int p2, int p3, float p4, float p5, int p6, float p7, float p8, int p9, int p10) { return this; }
	public SDL_MouseWheelEvent set(SDL_MouseWheelEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_MouseWheelEvent malloc() { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent calloc() { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent create() { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent create(long p0) { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent.Buffer malloc(int p0) { return new SDL_MouseWheelEvent.Buffer(); }
	public static SDL_MouseWheelEvent.Buffer calloc(int p0) { return new SDL_MouseWheelEvent.Buffer(); }
	public static SDL_MouseWheelEvent.Buffer create(int p0) { return new SDL_MouseWheelEvent.Buffer(); }
	public static SDL_MouseWheelEvent.Buffer create(long p0, int p1) { return new SDL_MouseWheelEvent.Buffer(); }
	public static SDL_MouseWheelEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseWheelEvent(); }
	public static SDL_MouseWheelEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseWheelEvent.Buffer(); }
	public static SDL_MouseWheelEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseWheelEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_MouseWheelEvent, SDL_MouseWheelEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_MouseWheelEvent create() { return new SDL_MouseWheelEvent(); }
		public int type() { return 0; }
		public int which() { return 0; }
		public float x() { return 0; }
		public float y() { return 0; }
		public int direction() { return 0; }
		public SDL_MouseWheelEvent.Buffer type(int p0) { return this; }
		public SDL_MouseWheelEvent.Buffer which(int p0) { return this; }
		public SDL_MouseWheelEvent.Buffer x(float p0) { return this; }
		public SDL_MouseWheelEvent.Buffer y(float p0) { return this; }
		public SDL_MouseWheelEvent.Buffer direction(int p0) { return this; }
	}
}

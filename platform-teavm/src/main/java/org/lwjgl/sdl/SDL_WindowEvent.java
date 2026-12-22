package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_WindowEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int data1() { Object v = this.__f.get("data1"); return v == null ? 0 : (Integer) v; }
	public int data2() { Object v = this.__f.get("data2"); return v == null ? 0 : (Integer) v; }
	public SDL_WindowEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_WindowEvent data1(int p0) { this.__f.put("data1", p0); return this; }
	public SDL_WindowEvent data2(int p0) { this.__f.put("data2", p0); return this; }
	public SDL_WindowEvent set(int p0, long p1, int p2, int p3, int p4) { return this; }
	public SDL_WindowEvent set(SDL_WindowEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_WindowEvent malloc() { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent calloc() { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent create() { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent create(long p0) { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent.Buffer malloc(int p0) { return new SDL_WindowEvent.Buffer(); }
	public static SDL_WindowEvent.Buffer calloc(int p0) { return new SDL_WindowEvent.Buffer(); }
	public static SDL_WindowEvent.Buffer create(int p0) { return new SDL_WindowEvent.Buffer(); }
	public static SDL_WindowEvent.Buffer create(long p0, int p1) { return new SDL_WindowEvent.Buffer(); }
	public static SDL_WindowEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_WindowEvent(); }
	public static SDL_WindowEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_WindowEvent.Buffer(); }
	public static SDL_WindowEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_WindowEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_WindowEvent, SDL_WindowEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_WindowEvent create() { return new SDL_WindowEvent(); }
		public int type() { return 0; }
		public int data1() { return 0; }
		public int data2() { return 0; }
		public SDL_WindowEvent.Buffer type(int p0) { return this; }
		public SDL_WindowEvent.Buffer data1(int p0) { return this; }
		public SDL_WindowEvent.Buffer data2(int p0) { return this; }
	}
}

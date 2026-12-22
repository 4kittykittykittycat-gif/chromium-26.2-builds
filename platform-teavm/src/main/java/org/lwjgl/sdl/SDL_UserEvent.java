package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_UserEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int code() { Object v = this.__f.get("code"); return v == null ? 0 : (Integer) v; }
	public long data1() { Object v = this.__f.get("data1"); return v == null ? 0 : (Long) v; }
	public long data2() { Object v = this.__f.get("data2"); return v == null ? 0 : (Long) v; }
	public SDL_UserEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_UserEvent code(int p0) { this.__f.put("code", p0); return this; }
	public SDL_UserEvent data1(long p0) { this.__f.put("data1", p0); return this; }
	public SDL_UserEvent data2(long p0) { this.__f.put("data2", p0); return this; }
	public SDL_UserEvent set(int p0, long p1, int p2, int p3, long p4, long p5) { return this; }
	public SDL_UserEvent set(SDL_UserEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_UserEvent malloc() { return new SDL_UserEvent(); }
	public static SDL_UserEvent calloc() { return new SDL_UserEvent(); }
	public static SDL_UserEvent create() { return new SDL_UserEvent(); }
	public static SDL_UserEvent create(long p0) { return new SDL_UserEvent(); }
	public static SDL_UserEvent.Buffer malloc(int p0) { return new SDL_UserEvent.Buffer(); }
	public static SDL_UserEvent.Buffer calloc(int p0) { return new SDL_UserEvent.Buffer(); }
	public static SDL_UserEvent.Buffer create(int p0) { return new SDL_UserEvent.Buffer(); }
	public static SDL_UserEvent.Buffer create(long p0, int p1) { return new SDL_UserEvent.Buffer(); }
	public static SDL_UserEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_UserEvent(); }
	public static SDL_UserEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_UserEvent(); }
	public static SDL_UserEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_UserEvent.Buffer(); }
	public static SDL_UserEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_UserEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_UserEvent, SDL_UserEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_UserEvent create() { return new SDL_UserEvent(); }
		public int type() { return 0; }
		public int code() { return 0; }
		public long data1() { return 0; }
		public long data2() { return 0; }
		public SDL_UserEvent.Buffer type(int p0) { return this; }
		public SDL_UserEvent.Buffer code(int p0) { return this; }
		public SDL_UserEvent.Buffer data1(long p0) { return this; }
		public SDL_UserEvent.Buffer data2(long p0) { return this; }
	}
}

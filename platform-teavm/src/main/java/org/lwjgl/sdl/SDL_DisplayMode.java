package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_DisplayMode extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int displayID() { Object v = this.__f.get("displayID"); return v == null ? 0 : (Integer) v; }
	public int format() { Object v = this.__f.get("format"); return v == null ? 0 : (Integer) v; }
	public int w() { Object v = this.__f.get("w"); return v == null ? 0 : (Integer) v; }
	public int h() { Object v = this.__f.get("h"); return v == null ? 0 : (Integer) v; }
	public float refresh_rate() { Object v = this.__f.get("refresh_rate"); return v == null ? 0f : (Float) v; }
	public SDL_DisplayMode displayID(int p0) { this.__f.put("displayID", p0); return this; }
	public SDL_DisplayMode format(int p0) { this.__f.put("format", p0); return this; }
	public SDL_DisplayMode w(int p0) { this.__f.put("w", p0); return this; }
	public SDL_DisplayMode h(int p0) { this.__f.put("h", p0); return this; }
	public SDL_DisplayMode refresh_rate(float p0) { this.__f.put("refresh_rate", p0); return this; }
	public SDL_DisplayMode set(int p0, int p1, int p2, int p3, float p4, float p5, int p6, int p7) { return this; }
	public SDL_DisplayMode set(SDL_DisplayMode p0) { this.__f.put("set", p0); return this; }
	public static SDL_DisplayMode malloc() { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode calloc() { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode create() { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode create(long p0) { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode.Buffer malloc(int p0) { return new SDL_DisplayMode.Buffer(); }
	public static SDL_DisplayMode.Buffer calloc(int p0) { return new SDL_DisplayMode.Buffer(); }
	public static SDL_DisplayMode.Buffer create(int p0) { return new SDL_DisplayMode.Buffer(); }
	public static SDL_DisplayMode.Buffer create(long p0, int p1) { return new SDL_DisplayMode.Buffer(); }
	public static SDL_DisplayMode malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_DisplayMode(); }
	public static SDL_DisplayMode.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_DisplayMode.Buffer(); }
	public static SDL_DisplayMode.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_DisplayMode.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_DisplayMode, SDL_DisplayMode.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_DisplayMode create() { return new SDL_DisplayMode(); }
		public int displayID() { return 0; }
		public int format() { return 0; }
		public int w() { return 0; }
		public int h() { return 0; }
		public float refresh_rate() { return 0; }
		public SDL_DisplayMode.Buffer displayID(int p0) { return this; }
		public SDL_DisplayMode.Buffer format(int p0) { return this; }
		public SDL_DisplayMode.Buffer w(int p0) { return this; }
		public SDL_DisplayMode.Buffer h(int p0) { return this; }
		public SDL_DisplayMode.Buffer refresh_rate(float p0) { return this; }
	}
}

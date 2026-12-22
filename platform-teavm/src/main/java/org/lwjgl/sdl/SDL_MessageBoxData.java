package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_MessageBoxData extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int flags() { Object v = this.__f.get("flags"); return v == null ? 0 : (Integer) v; }
	public long window() { Object v = this.__f.get("window"); return v == null ? 0 : (Long) v; }
	public java.nio.ByteBuffer title() { return (java.nio.ByteBuffer) this.__f.get("title"); }
	public java.nio.ByteBuffer message() { return (java.nio.ByteBuffer) this.__f.get("message"); }
	public SDL_MessageBoxButtonData.Buffer buttons() { return (SDL_MessageBoxButtonData.Buffer) this.__f.get("buttons"); }
	public SDL_MessageBoxData flags(int p0) { this.__f.put("flags", p0); return this; }
	public SDL_MessageBoxData window(long p0) { this.__f.put("window", p0); return this; }
	public SDL_MessageBoxData title(java.nio.ByteBuffer p0) { this.__f.put("title", p0); return this; }
	public SDL_MessageBoxData message(java.nio.ByteBuffer p0) { this.__f.put("message", p0); return this; }
	public SDL_MessageBoxData buttons(SDL_MessageBoxButtonData.Buffer p0) { this.__f.put("buttons", p0); return this; }
	public SDL_MessageBoxData set(int p0, long p1, java.nio.ByteBuffer p2, java.nio.ByteBuffer p3, SDL_MessageBoxButtonData.Buffer p4, SDL_MessageBoxColorScheme p5) { return this; }
	public SDL_MessageBoxData set(SDL_MessageBoxData p0) { this.__f.put("set", p0); return this; }
	public static SDL_MessageBoxData malloc() { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData calloc() { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData create() { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData create(long p0) { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData.Buffer malloc(int p0) { return new SDL_MessageBoxData.Buffer(); }
	public static SDL_MessageBoxData.Buffer calloc(int p0) { return new SDL_MessageBoxData.Buffer(); }
	public static SDL_MessageBoxData.Buffer create(int p0) { return new SDL_MessageBoxData.Buffer(); }
	public static SDL_MessageBoxData.Buffer create(long p0, int p1) { return new SDL_MessageBoxData.Buffer(); }
	public static SDL_MessageBoxData malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MessageBoxData(); }
	public static SDL_MessageBoxData.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MessageBoxData.Buffer(); }
	public static SDL_MessageBoxData.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MessageBoxData.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_MessageBoxData, SDL_MessageBoxData.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_MessageBoxData create() { return new SDL_MessageBoxData(); }
		public int flags() { return 0; }
		public long window() { return 0; }
		public java.nio.ByteBuffer title() { return null; }
		public java.nio.ByteBuffer message() { return null; }
		public SDL_MessageBoxButtonData.Buffer buttons() { return null; }
		public SDL_MessageBoxData.Buffer flags(int p0) { return this; }
		public SDL_MessageBoxData.Buffer window(long p0) { return this; }
		public SDL_MessageBoxData.Buffer title(java.nio.ByteBuffer p0) { return this; }
		public SDL_MessageBoxData.Buffer message(java.nio.ByteBuffer p0) { return this; }
		public SDL_MessageBoxData.Buffer buttons(SDL_MessageBoxButtonData.Buffer p0) { return this; }
	}
}

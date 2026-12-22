package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_MessageBoxButtonData extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int flags() { Object v = this.__f.get("flags"); return v == null ? 0 : (Integer) v; }
	public int buttonID() { Object v = this.__f.get("buttonID"); return v == null ? 0 : (Integer) v; }
	public java.nio.ByteBuffer text() { return (java.nio.ByteBuffer) this.__f.get("text"); }
	public java.lang.String textString() { return (java.lang.String) this.__f.get("textString"); }
	public SDL_MessageBoxButtonData flags(int p0) { this.__f.put("flags", p0); return this; }
	public SDL_MessageBoxButtonData buttonID(int p0) { this.__f.put("buttonID", p0); return this; }
	public SDL_MessageBoxButtonData text(java.nio.ByteBuffer p0) { this.__f.put("text", p0); return this; }
	public SDL_MessageBoxButtonData set(int p0, int p1, java.nio.ByteBuffer p2) { return this; }
	public SDL_MessageBoxButtonData set(SDL_MessageBoxButtonData p0) { this.__f.put("set", p0); return this; }
	public static SDL_MessageBoxButtonData malloc() { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData calloc() { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData create() { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData create(long p0) { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData.Buffer malloc(int p0) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static SDL_MessageBoxButtonData.Buffer calloc(int p0) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static SDL_MessageBoxButtonData.Buffer create(int p0) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static SDL_MessageBoxButtonData.Buffer create(long p0, int p1) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static SDL_MessageBoxButtonData malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MessageBoxButtonData(); }
	public static SDL_MessageBoxButtonData.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static SDL_MessageBoxButtonData.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MessageBoxButtonData.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_MessageBoxButtonData, SDL_MessageBoxButtonData.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_MessageBoxButtonData create() { return new SDL_MessageBoxButtonData(); }
		public int flags() { return 0; }
		public int buttonID() { return 0; }
		public java.nio.ByteBuffer text() { return null; }
		public java.lang.String textString() { return null; }
		public SDL_MessageBoxButtonData.Buffer flags(int p0) { return this; }
		public SDL_MessageBoxButtonData.Buffer buttonID(int p0) { return this; }
		public SDL_MessageBoxButtonData.Buffer text(java.nio.ByteBuffer p0) { return this; }
	}
}

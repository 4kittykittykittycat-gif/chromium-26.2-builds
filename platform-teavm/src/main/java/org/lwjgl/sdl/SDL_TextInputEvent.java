package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_TextInputEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public java.nio.ByteBuffer text() { return (java.nio.ByteBuffer) this.__f.get("text"); }
	public java.lang.String textString() { return (java.lang.String) this.__f.get("textString"); }
	public SDL_TextInputEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_TextInputEvent text(java.nio.ByteBuffer p0) { this.__f.put("text", p0); return this; }
	public SDL_TextInputEvent set(int p0, long p1, int p2, java.nio.ByteBuffer p3) { return this; }
	public SDL_TextInputEvent set(SDL_TextInputEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_TextInputEvent malloc() { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent calloc() { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent create() { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent create(long p0) { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent.Buffer malloc(int p0) { return new SDL_TextInputEvent.Buffer(); }
	public static SDL_TextInputEvent.Buffer calloc(int p0) { return new SDL_TextInputEvent.Buffer(); }
	public static SDL_TextInputEvent.Buffer create(int p0) { return new SDL_TextInputEvent.Buffer(); }
	public static SDL_TextInputEvent.Buffer create(long p0, int p1) { return new SDL_TextInputEvent.Buffer(); }
	public static SDL_TextInputEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_TextInputEvent(); }
	public static SDL_TextInputEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_TextInputEvent.Buffer(); }
	public static SDL_TextInputEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_TextInputEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_TextInputEvent, SDL_TextInputEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_TextInputEvent create() { return new SDL_TextInputEvent(); }
		public int type() { return 0; }
		public java.nio.ByteBuffer text() { return null; }
		public java.lang.String textString() { return null; }
		public SDL_TextInputEvent.Buffer type(int p0) { return this; }
		public SDL_TextInputEvent.Buffer text(java.nio.ByteBuffer p0) { return this; }
	}
}

package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_MouseButtonEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int DOWN = 0;
	public static final int Y = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int which() { Object v = this.__f.get("which"); return v == null ? 0 : (Integer) v; }
	public byte button() { Object v = this.__f.get("button"); return v == null ? 0 : (Byte) v; }
	public boolean down() { Object v = this.__f.get("down"); return v == null ? false : (Boolean) v; }
	public byte clicks() { Object v = this.__f.get("clicks"); return v == null ? 0 : (Byte) v; }
	public float x() { Object v = this.__f.get("x"); return v == null ? 0f : (Float) v; }
	public float y() { Object v = this.__f.get("y"); return v == null ? 0f : (Float) v; }
	public SDL_MouseButtonEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_MouseButtonEvent which(int p0) { this.__f.put("which", p0); return this; }
	public SDL_MouseButtonEvent button(byte p0) { this.__f.put("button", p0); return this; }
	public SDL_MouseButtonEvent down(boolean p0) { this.__f.put("down", p0); return this; }
	public SDL_MouseButtonEvent clicks(byte p0) { this.__f.put("clicks", p0); return this; }
	public SDL_MouseButtonEvent x(float p0) { this.__f.put("x", p0); return this; }
	public SDL_MouseButtonEvent y(float p0) { this.__f.put("y", p0); return this; }
	public SDL_MouseButtonEvent set(int p0, long p1, int p2, int p3, byte p4, boolean p5, byte p6, float p7, float p8) { return this; }
	public SDL_MouseButtonEvent set(SDL_MouseButtonEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_MouseButtonEvent malloc() { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent calloc() { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent create() { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent create(long p0) { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent.Buffer malloc(int p0) { return new SDL_MouseButtonEvent.Buffer(); }
	public static SDL_MouseButtonEvent.Buffer calloc(int p0) { return new SDL_MouseButtonEvent.Buffer(); }
	public static SDL_MouseButtonEvent.Buffer create(int p0) { return new SDL_MouseButtonEvent.Buffer(); }
	public static SDL_MouseButtonEvent.Buffer create(long p0, int p1) { return new SDL_MouseButtonEvent.Buffer(); }
	public static SDL_MouseButtonEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_MouseButtonEvent(); }
	public static SDL_MouseButtonEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseButtonEvent.Buffer(); }
	public static SDL_MouseButtonEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_MouseButtonEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_MouseButtonEvent, SDL_MouseButtonEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_MouseButtonEvent create() { return new SDL_MouseButtonEvent(); }
		public int type() { return 0; }
		public int which() { return 0; }
		public byte button() { return 0; }
		public boolean down() { return false; }
		public byte clicks() { return 0; }
		public float x() { return 0; }
		public float y() { return 0; }
		public SDL_MouseButtonEvent.Buffer type(int p0) { return this; }
		public SDL_MouseButtonEvent.Buffer which(int p0) { return this; }
		public SDL_MouseButtonEvent.Buffer button(byte p0) { return this; }
		public SDL_MouseButtonEvent.Buffer down(boolean p0) { return this; }
		public SDL_MouseButtonEvent.Buffer clicks(byte p0) { return this; }
		public SDL_MouseButtonEvent.Buffer x(float p0) { return this; }
		public SDL_MouseButtonEvent.Buffer y(float p0) { return this; }
	}
}

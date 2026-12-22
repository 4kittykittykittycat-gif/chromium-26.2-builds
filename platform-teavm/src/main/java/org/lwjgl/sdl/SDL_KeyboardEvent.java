package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_KeyboardEvent extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int DOWN = 0;
	public static final int REPEAT = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public int which() { Object v = this.__f.get("which"); return v == null ? 0 : (Integer) v; }
	public int scancode() { Object v = this.__f.get("scancode"); return v == null ? 0 : (Integer) v; }
	public int key() { Object v = this.__f.get("key"); return v == null ? 0 : (Integer) v; }
	public short mod() { Object v = this.__f.get("mod"); return v == null ? 0 : (Short) v; }
	public boolean down() { Object v = this.__f.get("down"); return v == null ? false : (Boolean) v; }
	public boolean repeat() { Object v = this.__f.get("repeat"); return v == null ? false : (Boolean) v; }
	public SDL_KeyboardEvent type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_KeyboardEvent which(int p0) { this.__f.put("which", p0); return this; }
	public SDL_KeyboardEvent scancode(int p0) { this.__f.put("scancode", p0); return this; }
	public SDL_KeyboardEvent key(int p0) { this.__f.put("key", p0); return this; }
	public SDL_KeyboardEvent mod(short p0) { this.__f.put("mod", p0); return this; }
	public SDL_KeyboardEvent down(boolean p0) { this.__f.put("down", p0); return this; }
	public SDL_KeyboardEvent repeat(boolean p0) { this.__f.put("repeat", p0); return this; }
	public SDL_KeyboardEvent set(int p0, long p1, int p2, int p3, int p4, int p5, short p6, short p7, boolean p8, boolean p9) { return this; }
	public SDL_KeyboardEvent set(SDL_KeyboardEvent p0) { this.__f.put("set", p0); return this; }
	public static SDL_KeyboardEvent malloc() { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent calloc() { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent create() { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent create(long p0) { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent.Buffer malloc(int p0) { return new SDL_KeyboardEvent.Buffer(); }
	public static SDL_KeyboardEvent.Buffer calloc(int p0) { return new SDL_KeyboardEvent.Buffer(); }
	public static SDL_KeyboardEvent.Buffer create(int p0) { return new SDL_KeyboardEvent.Buffer(); }
	public static SDL_KeyboardEvent.Buffer create(long p0, int p1) { return new SDL_KeyboardEvent.Buffer(); }
	public static SDL_KeyboardEvent malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_KeyboardEvent(); }
	public static SDL_KeyboardEvent.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_KeyboardEvent.Buffer(); }
	public static SDL_KeyboardEvent.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_KeyboardEvent.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_KeyboardEvent, SDL_KeyboardEvent.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_KeyboardEvent create() { return new SDL_KeyboardEvent(); }
		public int type() { return 0; }
		public int which() { return 0; }
		public int scancode() { return 0; }
		public int key() { return 0; }
		public short mod() { return 0; }
		public boolean down() { return false; }
		public boolean repeat() { return false; }
		public SDL_KeyboardEvent.Buffer type(int p0) { return this; }
		public SDL_KeyboardEvent.Buffer which(int p0) { return this; }
		public SDL_KeyboardEvent.Buffer scancode(int p0) { return this; }
		public SDL_KeyboardEvent.Buffer key(int p0) { return this; }
		public SDL_KeyboardEvent.Buffer mod(short p0) { return this; }
		public SDL_KeyboardEvent.Buffer down(boolean p0) { return this; }
		public SDL_KeyboardEvent.Buffer repeat(boolean p0) { return this; }
	}
}

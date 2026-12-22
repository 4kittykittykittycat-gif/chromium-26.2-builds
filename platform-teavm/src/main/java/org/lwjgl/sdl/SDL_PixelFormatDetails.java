package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_PixelFormatDetails extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public int format() { Object v = this.__f.get("format"); return v == null ? 0 : (Integer) v; }
	public byte Rbits() { Object v = this.__f.get("Rbits"); return v == null ? 0 : (Byte) v; }
	public byte Gbits() { Object v = this.__f.get("Gbits"); return v == null ? 0 : (Byte) v; }
	public byte Bbits() { Object v = this.__f.get("Bbits"); return v == null ? 0 : (Byte) v; }
	public static SDL_PixelFormatDetails create(long p0) { return new SDL_PixelFormatDetails(); }
	public static SDL_PixelFormatDetails.Buffer create(long p0, int p1) { return new SDL_PixelFormatDetails.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_PixelFormatDetails, SDL_PixelFormatDetails.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_PixelFormatDetails create() { return new SDL_PixelFormatDetails(); }
		public int format() { return 0; }
		public byte Rbits() { return 0; }
		public byte Gbits() { return 0; }
		public byte Bbits() { return 0; }
	}
}

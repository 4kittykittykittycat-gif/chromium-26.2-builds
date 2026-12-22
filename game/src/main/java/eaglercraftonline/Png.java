package eaglercraftonline;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayOutputStream;

/** Writes a picture as PNG (world icons). The game's own writer is native code, which browsers don't have. */
public final class Png {
	private Png() {
	}

	private static final int[] CRC = new int[256];
	static {
		for (int i = 0; i < 256; i++) {
			int c = i;
			for (int k = 0; k < 8; k++) c = (c & 1) != 0 ? 0xEDB88320 ^ c >>> 1 : c >>> 1;
			CRC[i] = c;
		}
	}

	public static byte[] encode(NativeImage img) {
		int w = img.getWidth(), h = img.getHeight(), row = w * 4 + 1;
		byte[] raw = new byte[row * h];
		for (int y = 0, o = 0; y < h; y++) {
			raw[o++] = 0; // no filter
			for (int x = 0; x < w; x++) {
				int p = img.getPixel(x, y);
				raw[o++] = (byte)(p >> 16);
				raw[o++] = (byte)(p >> 8);
				raw[o++] = (byte)p;
				raw[o++] = (byte)(p >>> 24);
			}
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length + raw.length / 100 + 200);
		put(out, new byte[] { (byte)0x89, 'P', 'N', 'G', 13, 10, 26, 10 });
		byte[] head = new byte[13];
		int32(head, 0, w);
		int32(head, 4, h);
		head[8] = 8; // bits per color
		head[9] = 6; // RGBA
		chunk(out, "IHDR", head);
		chunk(out, "IDAT", zlib(raw));
		chunk(out, "IEND", new byte[0]);
		return out.toByteArray();
	}

	/** zlib data with uncompressed blocks: the pictures are small. */
	private static byte[] zlib(byte[] d) {
		ByteArrayOutputStream z = new ByteArrayOutputStream(d.length + d.length / 6000 + 64);
		z.write(0x78);
		z.write(0x01);
		int a = 1, b = 0;
		for (int at = 0; at < d.length || at == 0; ) {
			int n = Math.min(65535, d.length - at);
			z.write(at + n >= d.length ? 1 : 0);
			z.write(n);
			z.write(n >> 8);
			z.write(~n);
			z.write(~n >> 8);
			z.write(d, at, n);
			for (int i = at; i < at + n; i++) {
				a = (a + (d[i] & 255)) % 65521;
				b = (b + a) % 65521;
			}
			at += n;
			if (n == 0) break;
		}
		byte[] sum = new byte[4];
		int32(sum, 0, b << 16 | a);
		put(z, sum);
		return z.toByteArray();
	}

	private static void chunk(ByteArrayOutputStream out, String name, byte[] d) {
		byte[] n = new byte[4];
		int32(n, 0, d.length);
		put(out, n);
		int c = -1;
		for (int i = 0; i < 4; i++) {
			out.write(name.charAt(i));
			c = CRC[(c ^ name.charAt(i)) & 255] ^ c >>> 8;
		}
		for (byte x : d) c = CRC[(c ^ x) & 255] ^ c >>> 8;
		put(out, d);
		int32(n, 0, ~c);
		put(out, n);
	}

	private static void put(ByteArrayOutputStream out, byte[] b) {
		out.write(b, 0, b.length); // writeBytes is missing in the browser's Java library
	}

	private static void int32(byte[] b, int at, int v) {
		b[at] = (byte)(v >>> 24);
		b[at + 1] = (byte)(v >>> 16);
		b[at + 2] = (byte)(v >>> 8);
		b[at + 3] = (byte)v;
	}
}

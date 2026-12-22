package net.lax1dude.eaglercraft.v1_8.crypto;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * X25519 (RFC 7748) key agreement in plain Java, for the 26.4 login key exchange in the browser
 * (no JCA XDH provider there). Field arithmetic follows the well-known TweetNaCl formulation
 * (16 x 16-bit limbs, constant-time ladder).
 */
public final class EaglerX25519 {

	/** DER prefix of an X.509 SubjectPublicKeyInfo for an X25519 key (OID 1.3.101.110). */
	private static final byte[] X509_PREFIX = { 0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e, 0x03, 0x21, 0x00 };
	private static final long[] A24 = gf(new long[] { 0xDB41, 1 });
	private static final byte[] BASE_POINT = new byte[32];

	static {
		BASE_POINT[0] = 9;
	}

	private EaglerX25519() {
	}

	public static final class XPublicKey implements PublicKey {
		private static final long serialVersionUID = 1L;
		private final byte[] raw;

		public XPublicKey(final byte[] raw) {
			if (raw.length != 32) {
				throw new IllegalArgumentException("X25519 public keys are 32 bytes");
			}
			this.raw = raw.clone();
		}

		public byte[] raw() {
			return this.raw.clone();
		}

		@Override
		public String getAlgorithm() {
			return "XDH";
		}

		@Override
		public String getFormat() {
			return "X.509";
		}

		@Override
		public byte[] getEncoded() {
			byte[] out = Arrays.copyOf(X509_PREFIX, X509_PREFIX.length + 32);
			System.arraycopy(this.raw, 0, out, X509_PREFIX.length, 32);
			return out;
		}
	}

	public static final class XPrivateKey implements PrivateKey {
		private static final long serialVersionUID = 1L;
		private final byte[] scalar;

		XPrivateKey(final byte[] scalar) {
			this.scalar = scalar.clone();
		}

		byte[] scalar() {
			return this.scalar;
		}

		@Override
		public String getAlgorithm() {
			return "XDH";
		}

		@Override
		public String getFormat() {
			return "RAW";
		}

		@Override
		public byte[] getEncoded() {
			return this.scalar.clone();
		}
	}

	public static java.security.KeyPair generateKeyPair(final SecureRandom random) {
		byte[] scalar = new byte[32];
		random.nextBytes(scalar);
		return new java.security.KeyPair(new XPublicKey(scalarMult(scalar, BASE_POINT)), new XPrivateKey(scalar));
	}

	/** Raw 32-byte X25519 key from an X.509-encoded (or raw) public key. */
	public static byte[] rawPublicKey(final PublicKey key) {
		if (key instanceof XPublicKey x) {
			return x.raw();
		}
		byte[] enc = key.getEncoded();
		if (enc.length == 32) {
			return enc;
		}
		if (enc.length == X509_PREFIX.length + 32 && Arrays.equals(Arrays.copyOf(enc, X509_PREFIX.length), X509_PREFIX)) {
			return Arrays.copyOfRange(enc, X509_PREFIX.length, enc.length);
		}
		throw new IllegalArgumentException("not an X25519 public key");
	}

	public static byte[] agree(final PrivateKey own, final PublicKey peer) {
		if (!(own instanceof XPrivateKey x)) {
			throw new IllegalArgumentException("not an Eagler X25519 private key");
		}
		byte[] secret = scalarMult(x.scalar(), rawPublicKey(peer));
		int acc = 0;
		for (byte b : secret) {
			acc |= b;
		}
		if (acc == 0) {
			throw new IllegalStateException("X25519 shared secret is all zero (invalid peer key)");
		}
		return secret;
	}

	public static byte[] scalarMult(final byte[] scalar, final byte[] point) {
		byte[] z = scalar.clone();
		z[31] = (byte) ((z[31] & 127) | 64);
		z[0] &= (byte) 248;
		long[] x = new long[16];
		unpack(x, point);
		long[] a = new long[16], b = new long[16], c = new long[16], d = new long[16], e = new long[16], f = new long[16];
		System.arraycopy(x, 0, b, 0, 16);
		a[0] = 1;
		d[0] = 1;
		for (int i = 254; i >= 0; --i) {
			int r = ((z[i >>> 3] & 0xff) >>> (i & 7)) & 1;
			sel(a, b, r);
			sel(c, d, r);
			add(e, a, c);
			sub(a, a, c);
			add(c, b, d);
			sub(b, b, d);
			mul(d, e, e);
			mul(f, a, a);
			mul(a, c, a);
			mul(c, b, e);
			add(e, a, c);
			sub(a, a, c);
			mul(b, a, a);
			sub(c, d, f);
			mul(a, c, A24);
			add(a, a, d);
			mul(c, c, a);
			mul(a, d, f);
			mul(d, b, x);
			mul(b, e, e);
			sel(a, b, r);
			sel(c, d, r);
		}
		inv(c, c);
		mul(a, a, c);
		byte[] out = new byte[32];
		pack(out, a);
		return out;
	}

	private static long[] gf(final long[] init) {
		long[] r = new long[16];
		System.arraycopy(init, 0, r, 0, init.length);
		return r;
	}

	private static void carry(final long[] o) {
		for (int i = 0; i < 16; i++) {
			o[i] += 1L << 16;
			long c = o[i] >> 16;
			if (i < 15) {
				o[i + 1] += c - 1;
			} else {
				o[0] += 38 * (c - 1);
			}
			o[i] -= c << 16;
		}
	}

	private static void sel(final long[] p, final long[] q, final int b) {
		long c = ~(b - 1L);
		for (int i = 0; i < 16; i++) {
			long t = c & (p[i] ^ q[i]);
			p[i] ^= t;
			q[i] ^= t;
		}
	}

	private static void pack(final byte[] o, final long[] n) {
		long[] m = new long[16];
		long[] t = n.clone();
		carry(t);
		carry(t);
		carry(t);
		for (int j = 0; j < 2; j++) {
			m[0] = t[0] - 0xffed;
			for (int i = 1; i < 15; i++) {
				m[i] = t[i] - 0xffff - ((m[i - 1] >> 16) & 1);
				m[i - 1] &= 0xffff;
			}
			m[15] = t[15] - 0x7fff - ((m[14] >> 16) & 1);
			int b = (int) ((m[15] >> 16) & 1);
			m[14] &= 0xffff;
			sel(t, m, 1 - b);
		}
		for (int i = 0; i < 16; i++) {
			o[2 * i] = (byte) t[i];
			o[2 * i + 1] = (byte) (t[i] >> 8);
		}
	}

	private static void unpack(final long[] o, final byte[] n) {
		for (int i = 0; i < 16; i++) {
			o[i] = (n[2 * i] & 0xff) + ((long) (n[2 * i + 1] & 0xff) << 8);
		}
		o[15] &= 0x7fff;
	}

	private static void add(final long[] o, final long[] a, final long[] b) {
		for (int i = 0; i < 16; i++) {
			o[i] = a[i] + b[i];
		}
	}

	private static void sub(final long[] o, final long[] a, final long[] b) {
		for (int i = 0; i < 16; i++) {
			o[i] = a[i] - b[i];
		}
	}

	private static void mul(final long[] o, final long[] a, final long[] b) {
		long[] t = new long[31];
		for (int i = 0; i < 16; i++) {
			for (int j = 0; j < 16; j++) {
				t[i + j] += a[i] * b[j];
			}
		}
		for (int i = 0; i < 15; i++) {
			t[i] += 38 * t[i + 16];
		}
		System.arraycopy(t, 0, o, 0, 16);
		carry(o);
		carry(o);
	}

	private static void inv(final long[] o, final long[] i) {
		long[] c = i.clone();
		for (int a = 253; a >= 0; a--) {
			mul(c, c, c);
			if (a != 2 && a != 4) {
				mul(c, c, i);
			}
		}
		System.arraycopy(c, 0, o, 0, 16);
	}
}

package net.lax1dude.eaglercraft.v1_8.crypto;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** HMAC-SHA256 (RFC 2104) and HKDF-SHA256 (RFC 5869) over MessageDigest("SHA-256"). */
public final class EaglerHmacSha256 {
	private static final int BLOCK = 64;
	private final MessageDigest inner;
	private final MessageDigest outer;

	public EaglerHmacSha256(final byte[] key) {
		try {
			this.inner = MessageDigest.getInstance("SHA-256");
			this.outer = MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
		byte[] k = key;
		if (k.length > BLOCK) {
			k = this.inner.digest(k);
		}
		byte[] ipad = new byte[BLOCK];
		byte[] opad = new byte[BLOCK];
		for (int i = 0; i < BLOCK; i++) {
			byte kb = i < k.length ? k[i] : 0;
			ipad[i] = (byte) (kb ^ 0x36);
			opad[i] = (byte) (kb ^ 0x5c);
		}
		this.inner.reset();
		this.inner.update(ipad);
		this.outer.update(opad);
	}

	public EaglerHmacSha256 update(final byte b) {
		this.inner.update(b);
		return this;
	}

	public EaglerHmacSha256 update(final byte[] data) {
		this.inner.update(data);
		return this;
	}

	public byte[] doFinal() {
		byte[] innerHash = this.inner.digest();
		this.outer.update(innerHash);
		return this.outer.digest();
	}

	public static byte[] hmac(final byte[] key, final byte[] data) {
		return new EaglerHmacSha256(key).update(data).doFinal();
	}

	/** HKDF-Extract then HKDF-Expand, for output lengths up to 255 * 32 bytes. */
	public static byte[] hkdf(final byte[] ikm, final byte[] salt, final byte[] info, final int length) {
		byte[] prk = hmac(salt.length == 0 ? new byte[32] : salt, ikm);
		byte[] out = new byte[length];
		byte[] t = new byte[0];
		int pos = 0;
		for (int counter = 1; pos < length; counter++) {
			EaglerHmacSha256 mac = new EaglerHmacSha256(prk);
			mac.update(t).update(info).update((byte) counter);
			t = mac.doFinal();
			int n = Math.min(t.length, length - pos);
			System.arraycopy(t, 0, out, pos, n);
			pos += n;
		}
		return out;
	}
}

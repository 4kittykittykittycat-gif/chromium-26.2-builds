/*
 * Eaglercraft Online: memory for data on its way to the graphics card, used again and again.
 */

package net.lax1dude.eaglercraft.v1_8.internal.webgl2;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;

/**
 * Every frame needs a few buffers for a moment. New ones each time are only given back when the browser cleans
 * up, and with much text on the screen the small direct memory ran out before that: "Out of memory" while drawing.
 */
final class ShadowPool {

	private static final int LARGEST = 22; // up to 4 MB are kept
	private static final int KEEP = 4; // of each size
	private static final ArrayDeque<?>[] free = new ArrayDeque<?>[LARGEST + 1];

	private ShadowPool() {
	}

	private static int sizeClass(int length) {
		return length <= 256 ? 8 : 32 - Integer.numberOfLeadingZeros(length - 1);
	}

	@SuppressWarnings("unchecked")
	private static ArrayDeque<ByteBuffer> list(int c) {
		ArrayDeque<ByteBuffer> l = (ArrayDeque<ByteBuffer>) free[c];
		if (l == null) {
			l = new ArrayDeque<>();
			free[c] = l;
		}
		return l;
	}

	/** A buffer with the limit at length, in the byte order of the graphics card. Its old content is still in it. */
	static ByteBuffer take(int length) {
		int c = sizeClass(length);
		ByteBuffer b = c > LARGEST ? null : list(c).pollLast();
		if (b == null) {
			b = ByteBuffer.allocateDirect(c > LARGEST ? length : 1 << c);
		}
		b.clear();
		b.limit(length);
		b.order(ByteOrder.LITTLE_ENDIAN);
		if (length <= 1024) {
			for (int i = 0; i < length; ++i) {
				b.put(i, (byte) 0);
			}
		}
		return b;
	}

	static void giveBack(ByteBuffer b) {
		int c = sizeClass(b.capacity());
		if (c <= LARGEST && b.capacity() == 1 << c) {
			ArrayDeque<ByteBuffer> l = list(c);
			if (l.size() < KEEP) {
				l.addLast(b);
			}
		}
	}
}

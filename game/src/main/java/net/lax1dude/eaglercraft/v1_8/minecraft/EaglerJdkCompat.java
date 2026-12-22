package net.lax1dude.eaglercraft.v1_8.minecraft;

import java.util.stream.Stream;

/** Eagler 26.4: replacements for JDK 9+/21+ methods the TeaVM 0.13 class library lacks. */
public final class EaglerJdkCompat {
	private EaglerJdkCompat() {
	}

	public static <T> Stream<T> streamOfNullable(final T value) {
		return value == null ? Stream.empty() : Stream.of(value);
	}

	/** Math.powExact(int, int) (JDK 25): throws ArithmeticException on overflow or a negative exponent. */
	public static int powExact(final int base, final int exponent) {
		if (exponent < 0) {
			throw new ArithmeticException("negative exponent");
		}
		int result = 1;
		int b = base;
		int e = exponent;
		while (e != 0) {
			if ((e & 1) != 0) {
				result = Math.multiplyExact(result, b);
			}
			e >>= 1;
			if (e != 0) {
				b = Math.multiplyExact(b, b);
			}
		}
		return result;
	}
}

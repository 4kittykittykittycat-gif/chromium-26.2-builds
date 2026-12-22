package net.lax1dude.eaglercraft.v1_8.teavmcompat.inject;

import java.io.IOException;

/**
 * Donor for java.io.Reader (Eagler 26.4): JDK 25's Reader.readAllAsString(), which 26.4's
 * shader loader uses. read(char[], int, int) is a placeholder the target already has.
 */
public abstract class ReaderInject {
	public abstract int read(char[] cbuf, int off, int len) throws IOException;

	public String readAllAsString() throws IOException {
		StringBuilder sb = new StringBuilder();
		char[] buf = new char[8192];
		int n;
		while ((n = read(buf, 0, buf.length)) >= 0) {
			sb.append(buf, 0, n);
		}
		return sb.toString();
	}
}

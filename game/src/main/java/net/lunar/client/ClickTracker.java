package net.lunar.client;

/** Ring buffers of click timestamps, used by CPS and Keystrokes. */
public final class ClickTracker {
	private static final int CAP = 64;
	private static final long WINDOW_MS = 1000L;

	private final long[] left = new long[CAP];
	private final long[] right = new long[CAP];
	private int leftHead;
	private int rightHead;

	void onPress(int button) {
		long now = System.currentTimeMillis();
		if (button == 0) {
			left[leftHead] = now;
			leftHead = (leftHead + 1) % CAP;
		} else if (button == 1) {
			right[rightHead] = now;
			rightHead = (rightHead + 1) % CAP;
		}
	}

	public int leftCps() {
		return count(left);
	}

	public int rightCps() {
		return count(right);
	}

	private static int count(long[] buf) {
		long cutoff = System.currentTimeMillis() - WINDOW_MS;
		int n = 0;
		for (long t : buf) {
			if (t > cutoff) {
				n++;
			}
		}
		return n;
	}
}

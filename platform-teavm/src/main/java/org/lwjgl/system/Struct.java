package org.lwjgl.system;

/** Eagler 26.4 browser emulation: base of the emulated SDL struct classes (no native memory). */
public abstract class Struct {
	public void free() {
	}

	public void close() {
	}

	public long address() {
		return 0L;
	}
}

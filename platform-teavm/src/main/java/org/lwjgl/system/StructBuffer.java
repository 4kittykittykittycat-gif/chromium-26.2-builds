package org.lwjgl.system;

/** Eagler 26.4 browser emulation of LWJGL's StructBuffer: a growable list of struct objects. */
public abstract class StructBuffer<T extends Struct, SELF extends StructBuffer<T, SELF>> implements Iterable<T> {
	private final java.util.ArrayList<T> items = new java.util.ArrayList<>();

	protected abstract T create();

	public T get(final int index) {
		while (this.items.size() <= index) {
			this.items.add(this.create());
		}
		return this.items.get(index);
	}

	public int remaining() {
		return this.items.size();
	}

	public int limit() {
		return this.items.size();
	}

	public int capacity() {
		return this.items.size();
	}

	@Override
	public java.util.Iterator<T> iterator() {
		return this.items.iterator();
	}

	public void free() {
	}

	public void close() {
	}
}

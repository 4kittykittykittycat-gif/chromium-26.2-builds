package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3: SDL logging is never routed to Java in the browser. */
public abstract class SDL_LogOutputFunction implements SDL_LogOutputFunctionI {
	public static SDL_LogOutputFunction create(final SDL_LogOutputFunctionI instance) {
		return new SDL_LogOutputFunction() {
			@Override
			public void invoke(final long userdata, final int category, final int priority, final long message) {
				instance.invoke(userdata, category, priority, message);
			}
		};
	}

	public static String getMessage(final long message) {
		return "";
	}

	public void free() {
	}

	public void close() {
	}
}

package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3. */
@FunctionalInterface
public interface SDL_LogOutputFunctionI {
	void invoke(long userdata, int category, int priority, long message);
}

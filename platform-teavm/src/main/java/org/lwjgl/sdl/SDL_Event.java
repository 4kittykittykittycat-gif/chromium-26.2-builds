package org.lwjgl.sdl;

/** Eagler 26.4 browser emulation of LWJGL SDL3 (generated signatures; see SDLWeb for behaviour). */
public class SDL_Event extends org.lwjgl.system.Struct {
	private final java.util.HashMap<String, Object> __f = new java.util.HashMap<>();
	public static final int RENDER = 0;
	public int type() { Object v = this.__f.get("type"); return v == null ? 0 : (Integer) v; }
	public SDL_CommonEvent common() { Object v = this.__f.get("common"); if (v == null) { v = new SDL_CommonEvent(); this.__f.put("common", v); } return (SDL_CommonEvent) v; }
	public SDL_DisplayEvent display() { Object v = this.__f.get("display"); if (v == null) { v = new SDL_DisplayEvent(); this.__f.put("display", v); } return (SDL_DisplayEvent) v; }
	public SDL_WindowEvent window() { Object v = this.__f.get("window"); if (v == null) { v = new SDL_WindowEvent(); this.__f.put("window", v); } return (SDL_WindowEvent) v; }
	public SDL_KeyboardEvent key() { Object v = this.__f.get("key"); if (v == null) { v = new SDL_KeyboardEvent(); this.__f.put("key", v); } return (SDL_KeyboardEvent) v; }
	public SDL_TextEditingEvent edit() { Object v = this.__f.get("edit"); if (v == null) { v = new SDL_TextEditingEvent(); this.__f.put("edit", v); } return (SDL_TextEditingEvent) v; }
	public SDL_TextInputEvent text() { Object v = this.__f.get("text"); if (v == null) { v = new SDL_TextInputEvent(); this.__f.put("text", v); } return (SDL_TextInputEvent) v; }
	public SDL_MouseMotionEvent motion() { Object v = this.__f.get("motion"); if (v == null) { v = new SDL_MouseMotionEvent(); this.__f.put("motion", v); } return (SDL_MouseMotionEvent) v; }
	public SDL_MouseButtonEvent button() { Object v = this.__f.get("button"); if (v == null) { v = new SDL_MouseButtonEvent(); this.__f.put("button", v); } return (SDL_MouseButtonEvent) v; }
	public SDL_MouseWheelEvent wheel() { Object v = this.__f.get("wheel"); if (v == null) { v = new SDL_MouseWheelEvent(); this.__f.put("wheel", v); } return (SDL_MouseWheelEvent) v; }
	public SDL_UserEvent user() { Object v = this.__f.get("user"); if (v == null) { v = new SDL_UserEvent(); this.__f.put("user", v); } return (SDL_UserEvent) v; }
	public SDL_RenderEvent render() { Object v = this.__f.get("render"); if (v == null) { v = new SDL_RenderEvent(); this.__f.put("render", v); } return (SDL_RenderEvent) v; }
	public SDL_DropEvent drop() { Object v = this.__f.get("drop"); if (v == null) { v = new SDL_DropEvent(); this.__f.put("drop", v); } return (SDL_DropEvent) v; }
	public SDL_ClipboardEvent clipboard() { Object v = this.__f.get("clipboard"); if (v == null) { v = new SDL_ClipboardEvent(); this.__f.put("clipboard", v); } return (SDL_ClipboardEvent) v; }
	public SDL_Event type(int p0) { this.__f.put("type", p0); return this; }
	public SDL_Event common(SDL_CommonEvent p0) { this.__f.put("common", p0); return this; }
	public SDL_Event common(java.util.function.Consumer<SDL_CommonEvent> p0) { return this; }
	public SDL_Event display(SDL_DisplayEvent p0) { this.__f.put("display", p0); return this; }
	public SDL_Event display(java.util.function.Consumer<SDL_DisplayEvent> p0) { return this; }
	public SDL_Event window(SDL_WindowEvent p0) { this.__f.put("window", p0); return this; }
	public SDL_Event window(java.util.function.Consumer<SDL_WindowEvent> p0) { return this; }
	public SDL_Event key(SDL_KeyboardEvent p0) { this.__f.put("key", p0); return this; }
	public SDL_Event key(java.util.function.Consumer<SDL_KeyboardEvent> p0) { return this; }
	public SDL_Event edit(SDL_TextEditingEvent p0) { this.__f.put("edit", p0); return this; }
	public SDL_Event edit(java.util.function.Consumer<SDL_TextEditingEvent> p0) { return this; }
	public SDL_Event text(SDL_TextInputEvent p0) { this.__f.put("text", p0); return this; }
	public SDL_Event text(java.util.function.Consumer<SDL_TextInputEvent> p0) { return this; }
	public SDL_Event motion(SDL_MouseMotionEvent p0) { this.__f.put("motion", p0); return this; }
	public SDL_Event motion(java.util.function.Consumer<SDL_MouseMotionEvent> p0) { return this; }
	public SDL_Event button(SDL_MouseButtonEvent p0) { this.__f.put("button", p0); return this; }
	public SDL_Event button(java.util.function.Consumer<SDL_MouseButtonEvent> p0) { return this; }
	public SDL_Event wheel(SDL_MouseWheelEvent p0) { this.__f.put("wheel", p0); return this; }
	public SDL_Event wheel(java.util.function.Consumer<SDL_MouseWheelEvent> p0) { return this; }
	public SDL_Event user(SDL_UserEvent p0) { this.__f.put("user", p0); return this; }
	public SDL_Event user(java.util.function.Consumer<SDL_UserEvent> p0) { return this; }
	public SDL_Event render(SDL_RenderEvent p0) { this.__f.put("render", p0); return this; }
	public SDL_Event render(java.util.function.Consumer<SDL_RenderEvent> p0) { return this; }
	public SDL_Event drop(SDL_DropEvent p0) { this.__f.put("drop", p0); return this; }
	public SDL_Event drop(java.util.function.Consumer<SDL_DropEvent> p0) { return this; }
	public SDL_Event clipboard(SDL_ClipboardEvent p0) { this.__f.put("clipboard", p0); return this; }
	public SDL_Event clipboard(java.util.function.Consumer<SDL_ClipboardEvent> p0) { return this; }
	public SDL_Event set(SDL_Event p0) { this.__f.put("set", p0); return this; }
	public static SDL_Event malloc() { return new SDL_Event(); }
	public static SDL_Event calloc() { return new SDL_Event(); }
	public static SDL_Event create() { return new SDL_Event(); }
	public static SDL_Event create(long p0) { return new SDL_Event(); }
	public static SDL_Event.Buffer malloc(int p0) { return new SDL_Event.Buffer(); }
	public static SDL_Event.Buffer calloc(int p0) { return new SDL_Event.Buffer(); }
	public static SDL_Event.Buffer create(int p0) { return new SDL_Event.Buffer(); }
	public static SDL_Event.Buffer create(long p0, int p1) { return new SDL_Event.Buffer(); }
	public static SDL_Event malloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Event(); }
	public static SDL_Event calloc(org.lwjgl.system.MemoryStack p0) { return new SDL_Event(); }
	public static SDL_Event.Buffer malloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Event.Buffer(); }
	public static SDL_Event.Buffer calloc(int p0, org.lwjgl.system.MemoryStack p1) { return new SDL_Event.Buffer(); }
	public static class Buffer extends org.lwjgl.system.StructBuffer<SDL_Event, SDL_Event.Buffer> {
		public Buffer() {}
		@Override
		protected SDL_Event create() { return new SDL_Event(); }
		public int type() { return 0; }
		public SDL_CommonEvent common() { return null; }
		public SDL_DisplayEvent display() { return null; }
		public SDL_WindowEvent window() { return null; }
		public SDL_KeyboardEvent key() { return null; }
		public SDL_TextEditingEvent edit() { return null; }
		public SDL_TextInputEvent text() { return null; }
		public SDL_MouseMotionEvent motion() { return null; }
		public SDL_MouseButtonEvent button() { return null; }
		public SDL_MouseWheelEvent wheel() { return null; }
		public SDL_UserEvent user() { return null; }
		public SDL_RenderEvent render() { return null; }
		public SDL_DropEvent drop() { return null; }
		public SDL_ClipboardEvent clipboard() { return null; }
		public SDL_Event.Buffer type(int p0) { return this; }
		public SDL_Event.Buffer common(SDL_CommonEvent p0) { return this; }
		public SDL_Event.Buffer common(java.util.function.Consumer<SDL_CommonEvent> p0) { return this; }
		public SDL_Event.Buffer display(SDL_DisplayEvent p0) { return this; }
		public SDL_Event.Buffer display(java.util.function.Consumer<SDL_DisplayEvent> p0) { return this; }
		public SDL_Event.Buffer window(SDL_WindowEvent p0) { return this; }
		public SDL_Event.Buffer window(java.util.function.Consumer<SDL_WindowEvent> p0) { return this; }
		public SDL_Event.Buffer key(SDL_KeyboardEvent p0) { return this; }
		public SDL_Event.Buffer key(java.util.function.Consumer<SDL_KeyboardEvent> p0) { return this; }
		public SDL_Event.Buffer edit(SDL_TextEditingEvent p0) { return this; }
		public SDL_Event.Buffer edit(java.util.function.Consumer<SDL_TextEditingEvent> p0) { return this; }
		public SDL_Event.Buffer text(SDL_TextInputEvent p0) { return this; }
		public SDL_Event.Buffer text(java.util.function.Consumer<SDL_TextInputEvent> p0) { return this; }
		public SDL_Event.Buffer motion(SDL_MouseMotionEvent p0) { return this; }
		public SDL_Event.Buffer motion(java.util.function.Consumer<SDL_MouseMotionEvent> p0) { return this; }
		public SDL_Event.Buffer button(SDL_MouseButtonEvent p0) { return this; }
		public SDL_Event.Buffer button(java.util.function.Consumer<SDL_MouseButtonEvent> p0) { return this; }
		public SDL_Event.Buffer wheel(SDL_MouseWheelEvent p0) { return this; }
		public SDL_Event.Buffer wheel(java.util.function.Consumer<SDL_MouseWheelEvent> p0) { return this; }
		public SDL_Event.Buffer user(SDL_UserEvent p0) { return this; }
		public SDL_Event.Buffer user(java.util.function.Consumer<SDL_UserEvent> p0) { return this; }
		public SDL_Event.Buffer render(SDL_RenderEvent p0) { return this; }
		public SDL_Event.Buffer render(java.util.function.Consumer<SDL_RenderEvent> p0) { return this; }
		public SDL_Event.Buffer drop(SDL_DropEvent p0) { return this; }
		public SDL_Event.Buffer drop(java.util.function.Consumer<SDL_DropEvent> p0) { return this; }
		public SDL_Event.Buffer clipboard(SDL_ClipboardEvent p0) { return this; }
		public SDL_Event.Buffer clipboard(java.util.function.Consumer<SDL_ClipboardEvent> p0) { return this; }
	}
}

package net.lax1dude.eaglercraft.v1_8.minecraft;

/**
 * Eagler 26.4: Minecraft 26.4 moved from GLFW to SDL3. Its key events carry SDL scancodes
 * (USB HID usage ids), SDL keycodes, SDL modifier masks and SDL mouse button numbers. The
 * browser input layer still reports GLFW-style values, so translate them here.
 */
public final class SdlInputMap {
	private static final int[] GLFW_TO_SCANCODE = new int[349];

	static {
		for (int i = 0; i < 26; ++i) {
			GLFW_TO_SCANCODE[65 + i] = 4 + i; // A-Z
		}
		for (int i = 1; i <= 9; ++i) {
			GLFW_TO_SCANCODE[48 + i] = 29 + i; // 1-9
		}
		GLFW_TO_SCANCODE[48] = 39; // 0
		GLFW_TO_SCANCODE[32] = 44; // space
		GLFW_TO_SCANCODE[39] = 52; // apostrophe
		GLFW_TO_SCANCODE[44] = 54; // comma
		GLFW_TO_SCANCODE[45] = 45; // minus
		GLFW_TO_SCANCODE[46] = 55; // period
		GLFW_TO_SCANCODE[47] = 56; // slash
		GLFW_TO_SCANCODE[59] = 51; // semicolon
		GLFW_TO_SCANCODE[61] = 46; // equals
		GLFW_TO_SCANCODE[91] = 47; // [
		GLFW_TO_SCANCODE[92] = 49; // backslash
		GLFW_TO_SCANCODE[93] = 48; // ]
		GLFW_TO_SCANCODE[96] = 53; // grave
		GLFW_TO_SCANCODE[161] = 100; // world 1 (non-US backslash)
		GLFW_TO_SCANCODE[256] = 41; // escape
		GLFW_TO_SCANCODE[257] = 40; // enter
		GLFW_TO_SCANCODE[258] = 43; // tab
		GLFW_TO_SCANCODE[259] = 42; // backspace
		GLFW_TO_SCANCODE[260] = 73; // insert
		GLFW_TO_SCANCODE[261] = 76; // delete
		GLFW_TO_SCANCODE[262] = 79; // right
		GLFW_TO_SCANCODE[263] = 80; // left
		GLFW_TO_SCANCODE[264] = 81; // down
		GLFW_TO_SCANCODE[265] = 82; // up
		GLFW_TO_SCANCODE[266] = 75; // page up
		GLFW_TO_SCANCODE[267] = 78; // page down
		GLFW_TO_SCANCODE[268] = 74; // home
		GLFW_TO_SCANCODE[269] = 77; // end
		GLFW_TO_SCANCODE[280] = 57; // caps lock
		GLFW_TO_SCANCODE[281] = 71; // scroll lock
		GLFW_TO_SCANCODE[282] = 83; // num lock
		GLFW_TO_SCANCODE[283] = 70; // print screen
		GLFW_TO_SCANCODE[284] = 72; // pause
		for (int i = 0; i < 12; ++i) {
			GLFW_TO_SCANCODE[290 + i] = 58 + i; // F1-F12
		}
		for (int i = 0; i < 12; ++i) {
			GLFW_TO_SCANCODE[302 + i] = 104 + i; // F13-F24
		}
		GLFW_TO_SCANCODE[320] = 98; // keypad 0
		for (int i = 1; i <= 9; ++i) {
			GLFW_TO_SCANCODE[320 + i] = 88 + i; // keypad 1-9
		}
		GLFW_TO_SCANCODE[330] = 99; // keypad decimal
		GLFW_TO_SCANCODE[331] = 84; // keypad divide
		GLFW_TO_SCANCODE[332] = 85; // keypad multiply
		GLFW_TO_SCANCODE[333] = 86; // keypad subtract
		GLFW_TO_SCANCODE[334] = 87; // keypad add
		GLFW_TO_SCANCODE[335] = 88; // keypad enter
		GLFW_TO_SCANCODE[336] = 103; // keypad equal
		GLFW_TO_SCANCODE[340] = 225; // left shift
		GLFW_TO_SCANCODE[341] = 224; // left control
		GLFW_TO_SCANCODE[342] = 226; // left alt
		GLFW_TO_SCANCODE[343] = 227; // left super
		GLFW_TO_SCANCODE[344] = 229; // right shift
		GLFW_TO_SCANCODE[345] = 228; // right control
		GLFW_TO_SCANCODE[346] = 230; // right alt
		GLFW_TO_SCANCODE[347] = 231; // right super
		GLFW_TO_SCANCODE[348] = 101; // menu
	}

	private SdlInputMap() {
	}

	/** GLFW key code to SDL scancode (0 = unknown). */
	public static int scancode(final int glfwKey) {
		return glfwKey >= 0 && glfwKey < GLFW_TO_SCANCODE.length ? GLFW_TO_SCANCODE[glfwKey] : 0;
	}

	/** GLFW key code to SDL keycode (lower-case character, or scancode | SDLK_SCANCODE_MASK). */
	public static int keycode(final int glfwKey) {
		if (glfwKey >= 65 && glfwKey <= 90) {
			return glfwKey + 32;
		}
		if (glfwKey >= 32 && glfwKey <= 96) {
			return glfwKey;
		}
		switch (glfwKey) {
			case 256: return 27;
			case 257: return 13;
			case 258: return 9;
			case 259: return 8;
			case 261: return 127;
			default:
				int sc = scancode(glfwKey);
				return sc == 0 ? 0 : (sc | 0x40000000);
		}
	}

	/** GLFW modifier bits to SDL keymod bits. */
	public static int modifiers(final int glfwMods) {
		int m = 0;
		if ((glfwMods & 1) != 0) m |= 0x0001; // shift
		if ((glfwMods & 2) != 0) m |= 0x0040; // control
		if ((glfwMods & 4) != 0) m |= 0x0100; // alt
		if ((glfwMods & 8) != 0) m |= 0x0400; // super
		if ((glfwMods & 16) != 0) m |= 0x2000; // caps lock
		if ((glfwMods & 32) != 0) m |= 0x1000; // num lock
		return m;
	}

	/** GLFW mouse button (0 left, 1 right, 2 middle) to SDL button (1 left, 2 middle, 3 right). */
	public static int mouseButton(final int glfwButton) {
		switch (glfwButton) {
			case 0: return 1;
			case 1: return 3;
			case 2: return 2;
			default: return glfwButton + 1;
		}
	}
}

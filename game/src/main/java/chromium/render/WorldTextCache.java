package chromium.render;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

/**
 * Chromium Client: world text cache (Oct 23).
 *
 * Holograms (text displays) and signs show the same text every frame, but the game laid every
 * letter out again each frame (finding each glyph, its colour, shadow and position, and making a
 * new object per letter). This keeps the laid-out text and only re-does it when the text, its
 * position or its colour changes. Drawing is exactly the same as before.
 *
 * Safety: obfuscated (&k) text and player-head / sprite glyphs are never kept. Everything is
 * thrown away when fonts are rebuilt (resource reload or font options, hooked in Minecraft), while
 * the loading overlay is up, when the world changes, and after 10 s without use.
 * Off switch: localStorage "_eaglercraftX.textCache" = "MA==" (base64 of "0").
 */
public final class WorldTextCache {

	private static final int MAX_ENTRIES = 4096;
	private static final long EXPIRE_MS = 10_000L;

	private static final class Entry {
		Font font;
		float x, y;
		int color, backgroundColor, outlineColor;
		boolean dropShadow;
		boolean noCache;
		Font.PreparedText text;
		Font.PreparedText outline;
		long lastUsed;
	}

	private static final Reference2ObjectOpenHashMap<FormattedCharSequence, Entry> ENTRIES = new Reference2ObjectOpenHashMap<>();

	private static boolean active = false;
	private static boolean enabled = true;
	private static long now = 0L;
	private static long nextSweep = 0L;
	private static long nextConfigCheck = 0L;
	private static ClientLevel lastLevel = null;

	private static int generation = 0;
	private static int seenGeneration = 0;

	// text that must not be kept: obfuscated (&k, changes every frame) and player-head / sprite
	// glyphs (their textures come and go), so only normal resource fonts are kept
	private static boolean unsafeFound;
	private static final FormattedCharSink UNSAFE_SCAN = new FormattedCharSink() {
		@Override
		public boolean accept(int position, Style style, int codepoint) {
			if (style.isObfuscated() || !(style.getFont() instanceof FontDescription.Resource)) {
				unsafeFound = true;
				return false;
			}
			return true;
		}
	};

	/** Fonts are being rebuilt (resource reload or font options): forget everything. */
	public static void invalidate() {
		++generation;
		if (!ENTRIES.isEmpty()) {
			ENTRIES.clear();
		}
	}

	private WorldTextCache() {
	}

	/** Called at the start of each text group (once or a few times per frame). */
	public static void beginGroup() {
		now = EagRuntime.steadyTimeMillis();
		if (now >= nextConfigCheck) {
			nextConfigCheck = now + 2000L;
			enabled = readEnabled();
		}
		Minecraft mc = Minecraft.getInstance();
		boolean ok = enabled && mc.gui.overlay() == null;
		if (generation != seenGeneration) {
			seenGeneration = generation;
			ok = false;
		}
		if (mc.level != lastLevel) {
			lastLevel = mc.level;
			ok = false;
		}
		if (!ok) {
			if (!ENTRIES.isEmpty()) {
				ENTRIES.clear();
			}
			active = false;
			return;
		}
		active = true;
		if (now >= nextSweep) {
			nextSweep = now + 2000L;
			if (ENTRIES.size() > MAX_ENTRIES) {
				ENTRIES.clear();
			} else if (!ENTRIES.isEmpty()) {
				ObjectIterator<Reference2ObjectMap.Entry<FormattedCharSequence, Entry>> it = ENTRIES.reference2ObjectEntrySet().fastIterator();
				while (it.hasNext()) {
					if (now - it.next().getValue().lastUsed > EXPIRE_MS) {
						it.remove();
					}
				}
			}
		}
	}

	private static boolean isUnsafe(FormattedCharSequence text) {
		unsafeFound = false;
		try {
			text.accept(UNSAFE_SCAN);
		} catch (Throwable t) {
			return true;
		}
		return unsafeFound;
	}

	/** Same result as font.prepareText(text, x, y, color, dropShadow, false, backgroundColor). */
	public static Font.PreparedText prepareText(Font font, FormattedCharSequence text, float x, float y, int color,
			boolean dropShadow, int backgroundColor) {
		if (!active || text == null) {
			return font.prepareText(text, x, y, color, dropShadow, false, backgroundColor);
		}
		Entry e = ENTRIES.get(text);
		if (e != null) {
			e.lastUsed = now;
			if (e.noCache) {
				return font.prepareText(text, x, y, color, dropShadow, false, backgroundColor);
			}
			if (e.text != null && e.outline == null && e.font == font && e.x == x && e.y == y && e.color == color
					&& e.dropShadow == dropShadow && e.backgroundColor == backgroundColor) {
				return e.text;
			}
		} else {
			e = new Entry();
			e.lastUsed = now;
			if (isUnsafe(text)) {
				e.noCache = true;
				ENTRIES.put(text, e);
				return font.prepareText(text, x, y, color, dropShadow, false, backgroundColor);
			}
			ENTRIES.put(text, e);
		}
		Font.PreparedText prepared = font.prepareText(text, x, y, color, dropShadow, false, backgroundColor);
		e.font = font;
		e.x = x;
		e.y = y;
		e.color = color;
		e.dropShadow = dropShadow;
		e.backgroundColor = backgroundColor;
		e.outlineColor = 0;
		e.outline = null;
		e.text = prepared;
		return prepared;
	}

	/**
	 * Outlined text (glow ink signs). Returns {outline, text}, the same as
	 * font.prepare8xTextOutline(text, x, y, outlineColor) and font.prepareText(text, x, y, color, false, false, 0).
	 */
	public static Font.PreparedText[] prepareOutlined(Font font, FormattedCharSequence text, float x, float y, int color,
			int outlineColor) {
		if (!active || text == null) {
			return new Font.PreparedText[] { font.prepare8xTextOutline(text, x, y, outlineColor),
					font.prepareText(text, x, y, color, false, false, 0) };
		}
		Entry e = ENTRIES.get(text);
		if (e != null) {
			e.lastUsed = now;
			if (e.noCache) {
				return new Font.PreparedText[] { font.prepare8xTextOutline(text, x, y, outlineColor),
						font.prepareText(text, x, y, color, false, false, 0) };
			}
			if (e.outline != null && e.text != null && e.font == font && e.x == x && e.y == y && e.color == color
					&& e.outlineColor == outlineColor) {
				return new Font.PreparedText[] { e.outline, e.text };
			}
		} else {
			e = new Entry();
			e.lastUsed = now;
			if (isUnsafe(text)) {
				e.noCache = true;
				ENTRIES.put(text, e);
				return new Font.PreparedText[] { font.prepare8xTextOutline(text, x, y, outlineColor),
						font.prepareText(text, x, y, color, false, false, 0) };
			}
			ENTRIES.put(text, e);
		}
		Font.PreparedText outline = font.prepare8xTextOutline(text, x, y, outlineColor);
		Font.PreparedText prepared = font.prepareText(text, x, y, color, false, false, 0);
		e.font = font;
		e.x = x;
		e.y = y;
		e.color = color;
		e.dropShadow = false;
		e.backgroundColor = 0;
		e.outlineColor = outlineColor;
		e.outline = outline;
		e.text = prepared;
		return new Font.PreparedText[] { outline, prepared };
	}

	private static boolean readEnabled() {
		try {
			byte[] b = EagRuntime.getStorage("textCache");
			return b == null || b.length == 0 || b[0] != (byte) '0';
		} catch (Throwable t) {
			return true;
		}
	}
}

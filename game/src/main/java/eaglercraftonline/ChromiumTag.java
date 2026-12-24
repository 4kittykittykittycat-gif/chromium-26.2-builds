package eaglercraftonline;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;

/**
 * Chromium tag: the logo in front of the names of people who play on Chromium Client, in the tab list, in chat and over
 * heads. My own name always has it, also in singleplayer and without an account. Who else gets it only the account server
 * decides; the page asks it (__eaglercraftOnlineTag). Red: owner, pink: media, gray: everyone else.
 */
public final class ChromiumTag {
	/** The font minecraft:chromium_logo: owner, media, player. Same file and characters as Chromium Social. */
	private static final char OWNER = '\ue100', MEDIA = '\ue101', PLAYER = '\ue102';
	private static final Style LOGO = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.withDefaultNamespace("chromium_logo"))).withColor(0xFFFFFF)
			.withItalic(false).withBold(false);
	private static final Map<String, Character> here = new HashMap<>();
	/** My own logo: what the account server said last (the page remembers it), gray until then. */
	private static char mine = PLAYER;
	private static String last = "";
	private static int ticks;
	/** Set right before a line the game knows the sender of. */
	private static String from;

	private ChromiumTag() {
	}

	/** Every client tick; asks the page once a second (the page asks the server every 30 seconds). */
	public static void tick() {
		if (++ticks % 20 != 0) return;
		String r = EaglercraftOnlineNet.call(EaglercraftOnlineBuild.TAG_BUILT_IN ? "__eaglercraftOnlineTagSeen" : "__eaglercraftOnlineTag", server() + "\t" + myName());
		if (r == null) r = "";
		if (r.equals(last)) return;
		last = r;
		here.clear();
		for (String line : r.split("\n")) {
			int i = line.indexOf(':');
			if (i <= 0) continue;
			String kind = line.substring(i + 1);
			char logo = "owner".equals(kind) ? OWNER : "media".equals(kind) ? MEDIA : PLAYER;
			if (line.startsWith("!me:")) mine = logo;
			else here.put(line.substring(0, i), logo);
		}
	}

	private static String server() {
		if (RealmHost.isHosting()) return RealmHost.getCode().isEmpty() ? "" : RealmHost.joinAddress(RealmHost.getCode());
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.isLocalServer()) return "";
		ServerData d = mc.getCurrentServer();
		return d == null || d.ip == null ? "" : d.ip;
	}

	private static String myName() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? "" : mc.player.getGameProfile().name();
	}

	private static boolean isMe(String name) {
		if (name == null || name.isEmpty()) return false;
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && name.equalsIgnoreCase(mc.player.getGameProfile().name()) || mc.getUser() != null && name.equalsIgnoreCase(mc.getUser().getName());
	}

	private static Character logo(String name) {
		if (isMe(name)) return mine;
		return name == null || here.isEmpty() ? null : here.get(name.toLowerCase(Locale.ROOT));
	}

	private static Component with(char logo, Component c) {
		return Component.empty().append(Component.literal(String.valueOf(logo)).setStyle(LOGO)).append(" ").append(c);
	}

	private record Part(Style style, String text) {
	}

	private static List<Part> parts(Component c) {
		List<Part> r = new java.util.ArrayList<>();
		c.visitWithoutResult((style, text) -> {
			if (!text.isEmpty()) r.add(new Part(style, text));
			return java.util.Optional.empty();
		}, Style.EMPTY);
		return r;
	}

	private static boolean isLogo(char c) {
		return c >= OWNER && c <= PLAYER;
	}

	/** Takes the logo characters out of what others wrote, so nobody can fake a tag by typing them. */
	private static Component clean(Component c) {
		String all = c.getString();
		boolean found = false;
		for (int i = 0; i < all.length() && !found; ++i) found = isLogo(all.charAt(i));
		if (!found) return c;
		MutableComponent r = Component.empty();
		for (Part part : parts(c)) {
			StringBuilder b = new StringBuilder();
			String t = part.text();
			for (int i = 0; i < t.length(); ++i) if (!isLogo(t.charAt(i))) b.append(t.charAt(i));
			if (b.length() > 0) r.append(Component.literal(b.toString()).setStyle(part.style()));
		}
		return r;
	}

	/** A name in the tab list, with the logo in front. Servers also make entries that aren't players: the name is in their text. */
	public static Component tab(String player, Component shown) {
		if (shown == null) return null;
		try {
			shown = clean(shown);
			Character l = logo(player);
			if (l == null && !isOnline(player, shown)) {
				for (String w : words(plain(shown.getString()))) {
					l = logo(w);
					if (l != null) break;
				}
			}
			return l == null ? shown : with(l, shown);
		} catch (Throwable t) {
			return shown;
		}
	}

	/** A real player's entry shows the player's own name somewhere. */
	private static boolean isOnline(String player, Component shown) {
		return player != null && !player.isEmpty() && plain(shown.getString()).toLowerCase(Locale.ROOT).contains(player.toLowerCase(Locale.ROOT));
	}

	/** The name over a player's head, with the logo in front. The server's rank and team colors stay. */
	public static Component name(String player, Component shown) {
		if (shown == null) return null;
		try {
			shown = clean(shown);
			Character l = logo(player);
			return l == null ? shown : with(l, shown);
		} catch (Throwable t) {
			return shown;
		}
	}

	/** My own name over my own head: when I look at myself (F5), but not on the little figure in the inventory. */
	public static boolean ownHead(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		return entity == mc.player && !mc.options.getCameraType().isFirstPerson() && !(mc.gui.screen() instanceof InventoryScreen)
				&& !(mc.gui.screen() instanceof CreativeModeInventoryScreen);
	}

	// ---- chat: who sent this line?

	/** Text without color codes (names can have one in front of every letter). */
	private static String plain(String s) {
		if (s.indexOf('\u00a7') < 0) return s;
		StringBuilder b = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); ++i) {
			if (s.charAt(i) == '\u00a7') ++i;
			else b.append(s.charAt(i));
		}
		return b.toString();
	}

	private static boolean word(char c) {
		return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_';
	}

	private static List<String> words(String s) {
		List<String> r = new java.util.ArrayList<>();
		for (int i = 0, start = -1; i <= s.length(); ++i) {
			if (i < s.length() && word(s.charAt(i))) {
				if (start < 0) start = i;
			} else if (start >= 0) {
				r.add(s.substring(start, i));
				start = -1;
			}
		}
		return r;
	}

	/** Everyone in the tab list, me, and whoever the account server says is here (some servers hide the list). */
	private static Set<String> players() {
		Set<String> r = new HashSet<>(here.keySet());
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() != null) {
			for (PlayerInfo i : mc.getConnection().getOnlinePlayers()) r.add(i.getProfile().name().toLowerCase(Locale.ROOT));
		}
		if (mc.player != null) r.add(mc.player.getGameProfile().name().toLowerCase(Locale.ROOT));
		return r;
	}

	private static String known(String name, Set<String> players) {
		return name != null && players.contains(name.trim().toLowerCase(Locale.ROOT)) ? name.trim() : null;
	}

	/** "/msg NAME " and the like behind a name. */
	private static String fromCommand(String command, Set<String> players) {
		String[] p = command == null ? new String[0] : command.trim().split("\\s+");
		return p.length >= 2 && p[0].startsWith("/") ? known(p[1], players) : null;
	}

	private static String fromStyle(Style style, Set<String> players) {
		String n = known(style.getInsertion(), players);
		if (n != null) return n;
		if (style.getClickEvent() instanceof ClickEvent.SuggestCommand c) n = fromCommand(c.command(), players);
		else if (style.getClickEvent() instanceof ClickEvent.RunCommand c) n = fromCommand(c.command(), players);
		if (n == null && style.getHoverEvent() instanceof HoverEvent.ShowEntity h && h.entity().type == EntityTypes.PLAYER && h.entity().name.isPresent()) {
			n = known(plain(h.entity().name.get().getString()), players);
		}
		return n;
	}

	private static boolean separator(String s, int i) {
		char c = s.charAt(i);
		if (c == ':') return !(i > 0 && i + 1 < s.length() && Character.isDigit(s.charAt(i - 1)) && Character.isDigit(s.charAt(i + 1))); // 12:30
		return c == '>' || c == '\u00bb' || c == '\u203a' || c == '\u2192' || c == '\u279c' || c == '\u2794' || c == '\u27a4' || c == '\u27a5' || c == '\u25b6'
				|| c == '\u25ba' || c == '\u21e8' || c == '\u21d2' || c == '\u279f';
	}

	/** The first word that is a player's name, unless the line says before it that someone else is talking ("Bob: maz_35 is cool"). */
	private static String fromText(String s, Set<String> players) {
		boolean before = false, talking = false; // a separator, and a word after it
		int brackets = 0; // "[Lv: 5]" says nothing about who talks
		for (int i = 0, start = -1; i <= s.length(); ++i) {
			if (i < s.length() && word(s.charAt(i))) {
				if (start < 0) start = i;
				continue;
			}
			if (start >= 0) {
				String w = s.substring(start, i);
				if (start > 0 && (s.charAt(start - 1) == '.' || s.charAt(start - 1) == '*') && players.contains(s.substring(start - 1, i).toLowerCase(Locale.ROOT))) {
					return s.substring(start - 1, i); // Bedrock players on Java servers
				}
				if (known(w, players) != null) {
					if (talking) return null;
					if (!before) return w;
					for (int k = i; k < Math.min(s.length(), i + 24); ++k) { // "Rank: name > hi"
						if (separator(s, k)) return w;
						if (word(s.charAt(k)) && k == i + 1 && s.charAt(i) == ' ') return null;
					}
					return null;
				}
				if (start > 0 && s.charAt(start - 1) == '<' && i < s.length() && s.charAt(i) == '>') return w; // someone who isn't in the list
				talking |= before && brackets == 0;
				start = -1;
			}
			if (i >= s.length()) break;
			char c = s.charAt(i);
			if (c == '[' || c == '(') ++brackets;
			else if ((c == ']' || c == ')') && brackets > 0) --brackets;
			else if (brackets == 0 && separator(s, i)) before = true;
		}
		return null;
	}

	/** Lines the game itself makes ("maz_35 joined the game", answers to commands) aren't from anyone. */
	private static boolean isChat(Component c) {
		// red error messages are wrapped in an empty text
		while (c.getSiblings().size() == 1 && !(c.getContents() instanceof TranslatableContents) && c.plainCopy().getString().isEmpty()) c = c.getSiblings().get(0);
		if (!(c.getContents() instanceof TranslatableContents t)) return true;
		String k = t.getKey();
		return k.startsWith("chat.type.text") || k.startsWith("chat.type.team") || k.equals("chat.type.emote") || k.equals("chat.type.announcement")
				|| k.equals("commands.message.display.incoming") || !k.contains(".");
	}

	private static String sender(Component c) {
		if (!isChat(c)) return null;
		String text = plain(c.getString());
		if (text.startsWith("You whisper")) return null;
		Set<String> players = players();
		String written = fromText(text, players);
		int at = 0, writtenAt = written == null ? Integer.MAX_VALUE : text.indexOf(written);
		for (Part part : parts(c)) {
			if (at > writtenAt) break; // a name behind the sender's is only mentioned
			String n = fromStyle(part.style(), players);
			if (n != null) return n;
			at += plain(part.text()).length();
		}
		return written;
	}

	/** The game knows who sent the next line (player chat). */
	public static void sentBy(String name) {
		from = name;
	}

	/** A chat line from the server, with the sender's logo in front. The line keeps its colors, hover and click. */
	public static Component chat(Component c) {
		String sender = from;
		from = null;
		if (c == null) return null;
		try {
			c = clean(c);
			Character l = logo(sender != null && !sender.isEmpty() ? sender : sender(c));
			return l == null ? c : with(l, c);
		} catch (Throwable t) {
			return c;
		}
	}
}

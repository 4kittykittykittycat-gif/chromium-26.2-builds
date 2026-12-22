package chromium;

import java.util.ArrayList;
import java.util.List;
import org.teavm.jso.JSBody;

/**
 * Chromium Client: the "Top Servers" list in Multiplayer. The game page fetches it from
 * chromiumclient.com/api/servers (set in Chromium Panel) and keeps the last copy for offline play.
 */
public final class TopServers {
	private TopServers() {
	}

	@JSBody(script = "try { var l = window.__chromiumTopServers; if (!l || typeof l.length !== 'number') return null;"
			+ " var now = Date.now(), out = [];"
			+ " for (var i = 0; i < l.length && out.length < 12; i++) { var s = l[i];"
			+ "  if (!s || !s.addr || (s.until && s.until < now) || (s.start && s.start > now)) continue;"
			+ "  out.push(String(s.name || s.addr).replace(/\\n/g, ' ').slice(0, 40) + '\\n' + String(s.addr).replace(/\\s/g, '').slice(0, 200)); }"
			+ " return out.join('\\n'); } catch (e) { return null; }")
	private static native String raw();

	/** Name and address of each server to show, in order. Empty until the site has answered once. */
	public static List<String[]> list() {
		String r;
		try {
			r = raw();
		} catch (Throwable t) {
			r = null;
		}
		List<String[]> out = new ArrayList<>();
		if (r == null || r.isEmpty()) {
			return out;
		}
		String[] parts = r.split("\n");
		for (int i = 0; i + 1 < parts.length; i += 2) {
			out.add(new String[] { parts[i], parts[i + 1] });
		}
		return out;
	}

	/** Changes whenever the list does, so the screen only rebuilds its entries when needed. */
	public static String key(List<String[]> list) {
		StringBuilder b = new StringBuilder();
		for (String[] s : list) {
			b.append(s[0]).append('\u0001').append(s[1]).append('\u0002');
		}
		return b.toString();
	}
}

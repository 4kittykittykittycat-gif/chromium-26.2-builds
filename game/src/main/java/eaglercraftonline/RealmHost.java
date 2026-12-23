package eaglercraftonline;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26;
import net.lax1dude.eaglercraft.v1_8.sp.internal.ClientPlatformSingleplayer;
import net.lax1dude.eaglercraft.v1_8.sp.ipc.IPCPacket17ConfigureLAN;
import net.lax1dude.eaglercraft.v1_8.sp.server.ServerWorkerProtocol;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

/**
 * Eaglercraft Online Realms: shares the world running in this browser through the Realms hub. Each player is a stream
 * of ordinary Java protocol bytes. this version's LAN bridge already speaks exactly that, so a stream is simply a LAN peer
 * ("realm" + 11 digits) and the bytes pass through untouched. The hub translates other versions.
 */
public final class RealmHost {
	private RealmHost() {
	}

	/** Marks a LAN peer as a realm player; the browser side sends these to the hub instead of a LAN relay. */
	public static final String PEER = ServerWorkerProtocol.REALM_PEER_PREFIX;

	private static final class Stream {
		boolean paused;
	}

	private static boolean hosting, isPublic, isSecure = true;
	/** Secure Mode choice on the Realms screen (on unless the host turns it off). */
	public static boolean secureChoice = true;
	private static String code = "", error = "";
	private static long lastInfo;
	private static boolean iconSent;
	private static final Map<String, Stream> streams = new LinkedHashMap<>();

	public static boolean isHosting() {
		return hosting;
	}

	public static boolean isPublic() {
		return isPublic;
	}

	public static boolean isSecure() {
		return isSecure;
	}

	public static String getCode() {
		return code;
	}

	public static String getError() {
		return error;
	}

	public static int players() {
		return streams.size() + 1;
	}

	private static String peer(String stream) {
		StringBuilder b = new StringBuilder(PEER);
		for (int i = stream.length(); i < 16 - PEER.length(); ++i) b.append('0');
		return b.append(stream).toString();
	}

	public static boolean start(boolean makePublic, boolean secureMode) {
		if (hosting) return true;
		Minecraft mc = Minecraft.getInstance();
		if (!SingleplayerServerController26.isWorldReady() || mc.gameMode == null || !ClientPlatformSingleplayer.isServerWorkerMode()) {
			error = "Open a world first.";
			return false;
		}
		GameType gt = mc.gameMode.getPlayerMode();
		String r = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmHost", (makePublic ? "1" : "0") + "|" + SharedConstants.getProtocolVersion() + "|"
				+ SharedConstants.getCurrentVersion().name() + "|" + gt.getName() + "|8|" + (secureMode ? "1" : "0"));
		if (!"ok".equals(r)) {
			error = "busy".equals(r) ? "A realm is already open." : "Realms aren't available here.";
			return false;
		}
		// guests never get commands; the list carries Secure Mode to the server worker
		SingleplayerServerController26.eoSend(new IPCPacket17ConfigureLAN(gt.getId(), false, Collections.singletonList("realm:" + (secureMode ? "1" : "0"))));
		SingleplayerServerController26.setServerPublished(true);
		hosting = true;
		isPublic = makePublic;
		isSecure = secureMode;
		iconSent = false;
		lastInfo = 0L;
		code = "";
		error = "";
		return true;
	}

	public static void stop() {
		if (hosting) close("");
	}

	private static long closingAt;

	/** Close Realm: guests are told why first, then the realm closes. */
	public static void closeNicely() {
		if (!hosting || closingAt != 0L) return;
		if (streams.isEmpty()) {
			close("");
			return;
		}
		hostCommand("close");
		closingAt = System.currentTimeMillis() + 1000L;
	}

	private static void close(String why) {
		closingAt = 0L;
		for (String p : streams.keySet()) control("close:" + p);
		streams.clear();
		EaglercraftOnlineNet.call("__eaglercraftOnlineRealmStop", "");
		hosting = false;
		code = "";
		error = why;
		if (SingleplayerServerController26.isWorldReady()) {
			SingleplayerServerController26.eoSend(new IPCPacket17ConfigureLAN(255, false, Collections.emptyList()));
		}
		SingleplayerServerController26.setServerPublished(false);
	}

	private static void control(String command) {
		ClientPlatformSingleplayer.sendDataBatch(ServerWorkerProtocol.LAN_CONTROL_CHANNEL, command.getBytes(StandardCharsets.UTF_8));
	}

	/** Every frame while hosting: hub events in, players' bytes to the integrated server. */
	public static void frame() {
		if (!hosting) return;
		if (!SingleplayerServerController26.isWorldReady()) {
			close("");
			return;
		}
		if (closingAt != 0L && System.currentTimeMillis() >= closingAt) {
			close("");
			return;
		}
		String ev = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmPoll", "");
		if (ev != null && !ev.isEmpty()) {
			for (String line : ev.split("\n")) {
				String[] p = line.split("\t", 3);
				switch (p[0]) {
				case "code":
					code = p.length > 1 ? p[1] : "";
					break;
				case "error":
					close(p.length > 1 ? p[1] : "Realm closed.");
					return;
				case "open": {
					String id = peer(p[1]);
					streams.put(id, new Stream());
					control("open:" + id);
					break;
				}
				case "close": {
					String id = peer(p[1]);
					if (streams.remove(id) != null) control("close:" + id);
					break;
				}
				case "data": {
					String id = peer(p[1]);
					if (p.length > 2 && streams.containsKey(id)) {
						ClientPlatformSingleplayer.sendDataBatch(ServerWorkerProtocol.LAN_DATA_PREFIX + id, Base64.getDecoder().decode(p[2]));
					}
					break;
				}
				// the upload is behind: hold the server's packets until it catches up, so the page can't run out of memory
				case "pause":
				case "resume": {
					boolean on = p[0].equals("pause");
					for (Map.Entry<String, Stream> e : streams.entrySet()) {
						if (e.getValue().paused != on) {
							e.getValue().paused = on;
							control((on ? "pause:" : "resume:") + e.getKey());
						}
					}
					break;
				}
				// the server closed a player's connection (kick, ban or leave)
				case "gone":
					streams.remove(peer(p[1]));
					break;
				}
			}
		}
		long now = System.currentTimeMillis();
		if (!code.isEmpty() && now - lastInfo >= 5000L) { // only once the hub has answered (the tunnel is open)
			lastInfo = now;
			String icon = iconSent || !isPublic ? "" : WorldPicture.get();
			if (!icon.isEmpty()) iconSent = true;
			EaglercraftOnlineNet.call("__eaglercraftOnlineRealmInfo", players() + (icon.isEmpty() ? "" : "|" + icon));
		}
	}

	/** Banned names for Players & Bans (the server's reply to /realm bans). */
	public static List<String> bans = new ArrayList<>();

	/** True if this system message was realm data for the host's screens, not something to show. */
	public static boolean onSystemChat(Component c) {
		if (!hosting || c == null) return false;
		String t = c.getString();
		if (!t.startsWith(RealmGuard.BAN_LIST_MARKER)) return false;
		List<String> b = new ArrayList<>();
		for (String n : t.substring(RealmGuard.BAN_LIST_MARKER.length()).split(",")) if (!n.trim().isEmpty()) b.add(n.trim());
		bans = b;
		return true;
	}

	/** Host tools: sends /realm ... from the host's player (handled by the integrated server). */
	public static void hostCommand(String cmd) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() != null) mc.getConnection().sendCommand("realm " + cmd);
	}

	/** Address to join a realm by code. */
	public static String joinAddress(String c) {
		String a = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmAddr", c);
		return a == null ? "" : a;
	}
}

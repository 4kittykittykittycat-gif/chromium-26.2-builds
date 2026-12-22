package net.lunar.client.modules.hud;

import net.lunar.client.module.TextHudModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingModule extends TextHudModule {
	public PingModule() {
		super("PING", "Ping", "Displays your latency to the server.", false, 0.005f, 0.11f);
	}

	@Override
	protected String text() {
		ClientPacketListener connection = mc.getConnection();
		if (connection == null || mc.player == null) {
			return "-- ms";
		}
		PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
		return info == null ? "-- ms" : info.getLatency() + " ms";
	}

	@Override
	protected String sampleText() {
		return mc.player == null ? "42 ms" : text();
	}
}

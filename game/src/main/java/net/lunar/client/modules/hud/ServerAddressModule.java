package net.lunar.client.modules.hud;

import net.lunar.client.module.TextHudModule;
import net.minecraft.client.multiplayer.ServerData;

public final class ServerAddressModule extends TextHudModule {
	public ServerAddressModule() {
		super("SERVER_ADDRESS", "Server Address", "Shows the address of the server you are on.", false, 0.005f, 0.21f);
	}

	@Override
	protected String text() {
		if (mc.hasSingleplayerServer()) {
			return "Singleplayer";
		}
		ServerData server = mc.getCurrentServer();
		return server == null || server.ip == null ? "Not connected" : server.ip;
	}

	@Override
	protected String sampleText() {
		return mc.player == null ? "play.example.net" : text();
	}
}

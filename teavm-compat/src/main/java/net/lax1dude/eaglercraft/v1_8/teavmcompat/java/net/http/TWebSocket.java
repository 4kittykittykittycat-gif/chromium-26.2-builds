package net.lax1dude.eaglercraft.v1_8.teavmcompat.java.net.http;

/**
 * java.net.http.WebSocket — link-only mirror (Eagler 26.4). The Minecraft Services signaling
 * client that uses it is never started in the browser; only the shape is needed.
 */
public interface TWebSocket {
	java.util.concurrent.CompletableFuture<TWebSocket> sendText(CharSequence data, boolean last);

	java.util.concurrent.CompletableFuture<TWebSocket> sendClose(int statusCode, String reason);

	void request(long n);

	void abort();
}

package io.github.teunschuurmans.bettertogether.core.api;

import java.util.concurrent.CompletableFuture;

/** Opens one WebSocket. An interface so the queue socket is testable without a server. */
public interface WsTransport {

  /** Receives what the server sends. Called on a background thread. */
  interface Listener {
    void onText(String text);

    /** The connection closed; {@code code} is the WebSocket close code, -1 on a network error. */
    void onClose(int code, String reason);
  }

  /** An open connection. */
  interface Socket {
    void send(String text);

    void close();
  }

  /**
   * Connects with {@code Authorization: Bearer <token>}. The future fails with an {@link
   * ApiException} when the server refuses the upgrade or can't be reached.
   */
  CompletableFuture<Socket> connect(String url, String bearerToken, Listener listener);
}

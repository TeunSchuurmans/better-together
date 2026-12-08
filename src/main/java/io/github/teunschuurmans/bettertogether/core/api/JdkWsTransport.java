package io.github.teunschuurmans.bettertogether.core.api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;

/** {@link WsTransport} on the JDK's WebSocket client. */
public final class JdkWsTransport implements WsTransport {
  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  @Override
  public CompletableFuture<Socket> connect(String url, String bearerToken, Listener listener) {
    return client
        .newWebSocketBuilder()
        .header("Authorization", "Bearer " + bearerToken)
        .connectTimeout(Duration.ofSeconds(10))
        .buildAsync(URI.create(url), new Adapter(listener))
        .<Socket>thenApply(JdkSocket::new)
        .exceptionallyCompose(e -> CompletableFuture.failedFuture(translate(e)));
  }

  private static ApiException translate(Throwable e) {
    Throwable cause = e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
    if (cause instanceof WebSocketHandshakeException handshake) {
      int status = handshake.getResponse().statusCode();
      return status == 401
          ? new ApiException(401, "unauthorized", "Session expired. Log in again.", 0)
          : new ApiException(status, "http_" + status, "Live queue refused: " + status + ".", 0);
    }
    return ApiException.offline("Better Together server is offline.", cause);
  }

  private record JdkSocket(WebSocket socket) implements Socket {
    @Override
    public void send(String text) {
      socket.sendText(text, true);
    }

    @Override
    public void close() {
      socket.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
    }
  }

  private static final class Adapter implements WebSocket.Listener {
    private final Listener listener;
    private final StringBuilder partial = new StringBuilder();

    Adapter(Listener listener) {
      this.listener = listener;
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
      partial.append(data);
      if (last) {
        String text = partial.toString();
        partial.setLength(0);
        listener.onText(text);
      }
      webSocket.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
      listener.onClose(statusCode, reason);
      return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
      listener.onClose(-1, String.valueOf(error.getMessage()));
    }
  }
}

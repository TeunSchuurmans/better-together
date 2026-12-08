package io.github.teunschuurmans.bettertogether.core.api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.concurrent.CompletableFuture;

/**
 * The live queue connection ({@code /v1/ws}): says hello with the protocol version, turns the
 * server's messages into typed events, and sends the mod's reports. Messages are data only: nothing
 * the server sends makes the mod send chat or commands. Reconnecting is up to the caller.
 */
public final class QueueSocket {
  /** Close code the server uses when the mod is too old (mirrors HTTP 426). */
  public static final int CLOSE_UPDATE_REQUIRED = 4426;

  /** Close code when the same account connected from another game. */
  public static final int CLOSE_REPLACED = 4000;

  private static final Gson GSON = new Gson();

  /** Why the connection ended. */
  public enum Closed {
    NETWORK,
    UPDATE_REQUIRED,
    REPLACED,
    BY_CLIENT
  }

  /** What the server tells the mod. Called on a background thread. */
  public interface Events {
    default void onWelcome(WsModels.Welcome welcome) {}

    default void onQueues(WsModels.Queues queues) {}

    default void onOffers(WsModels.Offers offers) {}

    default void onInvited(WsModels.Invited invited) {}

    default void onError(WsModels.Error error) {}

    default void onClosed(Closed why) {}
  }

  /** Gives the Better Together session token, logging in when needed. */
  public interface TokenSource {
    String token() throws ApiException;

    /** Forgets a token the server refused, so the next {@link #token()} logs in again. */
    void invalidate();
  }

  private final String url;
  private final WsTransport transport;
  private final TokenSource tokens;
  private final Events events;
  private volatile WsTransport.Socket socket;
  private volatile boolean ready;
  private volatile boolean closing;

  public QueueSocket(String baseUrl, WsTransport transport, TokenSource tokens, Events events) {
    this.url = wsUrl(baseUrl);
    this.transport = transport;
    this.tokens = tokens;
    this.events = events;
  }

  /** {@code http://host:8080} becomes {@code ws://host:8080/v1/ws}; https becomes wss. */
  public static String wsUrl(String baseUrl) {
    String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    if (base.startsWith("https://")) {
      base = "wss://" + base.substring("https://".length());
    } else if (base.startsWith("http://")) {
      base = "ws://" + base.substring("http://".length());
    }
    return base + "/v1/ws";
  }

  /**
   * Connects and says hello. Blocks, so run it off the render thread. When the server refuses the
   * session token, logs in again once and retries.
   */
  public void connect() throws ApiException {
    try {
      open();
    } catch (ApiException e) {
      if (!"unauthorized".equals(e.code())) {
        throw e;
      }
      tokens.invalidate();
      open();
    }
  }

  private void open() throws ApiException {
    closing = false;
    ready = false;
    CompletableFuture<WsTransport.Socket> future =
        transport.connect(url, tokens.token(), new Listener());
    try {
      socket = future.join();
    } catch (RuntimeException e) {
      Throwable cause = e.getCause() != null ? e.getCause() : e;
      if (cause instanceof ApiException api) {
        throw api;
      }
      throw ApiException.offline("Better Together server is offline.", cause);
    }
    socket.send(GSON.toJson(new WsModels.Hello(ApiModels.PROTOCOL_VERSION)));
  }

  /** Whether the server welcomed the mod and the connection is still open. */
  public boolean isReady() {
    return ready && socket != null;
  }

  /** Closes the connection on purpose; {@link Events#onClosed} reports {@code BY_CLIENT}. */
  public void close() {
    closing = true;
    ready = false;
    WsTransport.Socket current = socket;
    socket = null;
    if (current != null) {
      current.close();
    }
  }

  /**
   * Sends one client message from {@link WsModels}.
   *
   * @return false when not connected, so the caller can try again later
   */
  public boolean send(Object message) {
    WsTransport.Socket current = socket;
    if (!ready || current == null) {
      return false;
    }
    current.send(GSON.toJson(message));
    return true;
  }

  /** Handles one server message; unknown or broken messages are ignored. */
  void receive(String text) {
    JsonObject json;
    try {
      json = JsonParser.parseString(text).getAsJsonObject();
    } catch (JsonParseException | IllegalStateException e) {
      return;
    }
    String type = json.has("type") ? json.get("type").getAsString() : "";
    try {
      switch (type) {
        case "welcome" -> {
          ready = true;
          events.onWelcome(GSON.fromJson(json, WsModels.Welcome.class));
        }
        case "queues" -> events.onQueues(GSON.fromJson(json, WsModels.Queues.class));
        case "offers" -> events.onOffers(GSON.fromJson(json, WsModels.Offers.class));
        case "invited" -> events.onInvited(GSON.fromJson(json, WsModels.Invited.class));
        case "error" -> events.onError(GSON.fromJson(json, WsModels.Error.class));
        default -> {
          // A newer server may send types this mod doesn't know yet (contract rule).
        }
      }
    } catch (JsonParseException e) {
      // Ignore a message this version can't read rather than drop the connection.
    }
  }

  void closed(int code) {
    ready = false;
    socket = null;
    Closed why;
    if (closing) {
      why = Closed.BY_CLIENT;
    } else if (code == CLOSE_UPDATE_REQUIRED) {
      why = Closed.UPDATE_REQUIRED;
    } else if (code == CLOSE_REPLACED) {
      why = Closed.REPLACED;
    } else {
      why = Closed.NETWORK;
    }
    events.onClosed(why);
  }

  private final class Listener implements WsTransport.Listener {
    @Override
    public void onText(String text) {
      receive(text);
    }

    @Override
    public void onClose(int code, String reason) {
      closed(code);
    }
  }
}

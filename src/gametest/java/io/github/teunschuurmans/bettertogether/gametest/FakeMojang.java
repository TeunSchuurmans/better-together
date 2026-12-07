package io.github.teunschuurmans.bettertogether.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake Mojang session server for game tests: answers Minecraft's {@code join} and the backend's
 * {@code hasJoined} the way Mojang does, on localhost. It also serves a copy of Mojang's discovery
 * document with every URL pointing here; the game reads it through authlib's own {@code
 * minecraft.api.discovery.host} property, set before it starts (see {@link MockMojangPreLaunch}),
 * so the mod's login code runs unchanged.
 *
 * <p>The access token in a join request is never read or kept: only the profile id and serverId.
 */
public final class FakeMojang implements AutoCloseable {
  /** Where Minecraft 26.3 reads its list of Mojang service URLs from. */
  static final String DISCOVERY_PATH = "/discovery/minecraft/client";

  private static volatile FakeMojang instance;

  private final HttpServer server;
  private final List<Join> joins = new CopyOnWriteArrayList<>();
  private volatile int joinStatus = 204;

  /** A recorded join: the player's undashed profile id and the serverId they joined. */
  public record Join(String profileId, String serverId) {}

  private FakeMojang() throws IOException {
    server = HttpServer.create(address(), 0);
    server.createContext("/session/minecraft/join", this::join);
    server.createContext("/session/minecraft/hasJoined", this::hasJoined);
    server.createContext(DISCOVERY_PATH, this::discovery);
    server.createContext("/", exchange -> respond(exchange, 404, ""));
    server.start();
  }

  /**
   * Where to listen: a random loopback port, or with {@code BT_E2E_MOJANG_PORT} set (full-stack
   * run) that port on all interfaces, so the backend in Docker can call {@code hasJoined}.
   */
  private static InetSocketAddress address() {
    String port = System.getenv("BT_E2E_MOJANG_PORT");
    return port == null || port.isBlank()
        ? new InetSocketAddress(InetAddress.getLoopbackAddress(), 0)
        : new InetSocketAddress(Integer.parseInt(port.trim()));
  }

  /** Starts the fake once per JVM and returns it. */
  public static synchronized FakeMojang start() {
    if (instance == null) {
      try {
        instance = new FakeMojang();
      } catch (IOException e) {
        throw new UncheckedIOException("Could not start the fake Mojang session server", e);
      }
    }
    return instance;
  }

  /** Stops the fake if it was started. */
  public static synchronized void stopIfRunning() {
    if (instance != null) {
      instance.close();
      instance = null;
    }
  }

  /** The running fake. */
  public static FakeMojang get() {
    FakeMojang current = instance;
    if (current == null) {
      throw new IllegalStateException("FakeMojang was not started before the game");
    }
    return current;
  }

  /** {@code http://127.0.0.1:<port>}. */
  public String url() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  /** Joins received so far. */
  public List<Join> joins() {
    return List.copyOf(joins);
  }

  /** Forgets joins and answers joins normally again. */
  public void reset() {
    joins.clear();
    joinStatus = 204;
  }

  /** Makes {@code join} answer with this status, for example 503 for "Mojang is down". */
  public void setJoinStatus(int status) {
    joinStatus = status;
  }

  /** The discovery document URL to give Minecraft. */
  public String discoveryUrl() {
    return url() + DISCOVERY_PATH;
  }

  /** Mojang's discovery document with every service URL pointing at this fake. */
  private void discovery(HttpExchange exchange) throws IOException {
    String template;
    try (InputStream in =
        FakeMojang.class.getClassLoader().getResourceAsStream("fake-mojang/discovery.json")) {
      template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    respond(exchange, 200, template.replace("${base}", url()));
  }

  private void join(HttpExchange exchange) throws IOException {
    if (!"POST".equals(exchange.getRequestMethod())) {
      respond(exchange, 405, "");
      return;
    }
    if (joinStatus != 204) {
      respond(exchange, joinStatus, "");
      return;
    }
    JsonObject body =
        JsonParser.parseString(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8))
            .getAsJsonObject();
    // Only these two fields are read; the accessToken stays untouched.
    String profileId = body.get("selectedProfile").getAsString().replace("-", "");
    joins.add(new Join(profileId, body.get("serverId").getAsString()));
    respond(exchange, 204, "");
  }

  private void hasJoined(HttpExchange exchange) throws IOException {
    Map<String, String> query = query(exchange.getRequestURI().getRawQuery());
    String username = query.get("username");
    String serverId = query.get("serverId");
    Join match =
        joins.stream().filter(join -> join.serverId().equals(serverId)).findFirst().orElse(null);
    if (username == null || match == null) {
      respond(exchange, 204, "");
      return;
    }
    JsonObject profile = new JsonObject();
    profile.addProperty("id", match.profileId());
    profile.addProperty("name", username);
    profile.add("properties", new JsonArray());
    respond(exchange, 200, profile.toString());
  }

  static Map<String, String> query(String raw) {
    Map<String, String> result = new HashMap<>();
    if (raw == null) {
      return result;
    }
    for (String pair : raw.split("&")) {
      int eq = pair.indexOf('=');
      if (eq > 0) {
        result.put(
            URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
            URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
      }
    }
    return result;
  }

  static void respond(HttpExchange exchange, int status, String body) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    if (!body.isEmpty()) {
      exchange.getResponseHeaders().set("Content-Type", "application/json");
    }
    exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
    if (bytes.length > 0) {
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }

  @Override
  public void close() {
    server.stop(0);
  }
}

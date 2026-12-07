package io.github.teunschuurmans.bettertogether.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake Better Together backend for mod-only game tests. It follows the API contract (errors are
 * the contract example files) and checks logins against {@link FakeMojang}'s {@code hasJoined},
 * like the real server does with Mojang. The real backend is tested end to end in the nightly
 * full-stack run.
 */
final class FakeBackend implements AutoCloseable {
  private static final SecureRandom RANDOM = new SecureRandom();

  private final HttpServer server;
  private final String mojangUrl;
  private final HttpClient http = HttpClient.newHttpClient();
  private final Set<String> challenges = ConcurrentHashMap.newKeySet();
  private final Map<String, String> sessions = new ConcurrentHashMap<>();
  private final List<String> issuedTokens = new CopyOnWriteArrayList<>();
  private final List<String> calls = new CopyOnWriteArrayList<>();
  private volatile String registrations = "{\"registrations\":[]}";

  FakeBackend(String mojangUrl) {
    this.mojangUrl = mojangUrl;
    try {
      server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not start the fake backend", e);
    }
    server.createContext("/", this::handle);
    server.start();
  }

  String url() {
    return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
  }

  /** "METHOD /path" of every call so far. */
  List<String> calls() {
    return List.copyOf(calls);
  }

  /** Every session token handed out, to check that none ends up in the log. */
  List<String> issuedTokens() {
    return List.copyOf(issuedTokens);
  }

  /** Drops all sessions, as if they expired (US-06). */
  void expireSessions() {
    sessions.clear();
  }

  private void handle(HttpExchange exchange) throws IOException {
    String route = exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath();
    calls.add(route);
    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    switch (route) {
      case "POST /v1/auth/challenge" -> challenge(exchange, body);
      case "POST /v1/auth/login" -> login(exchange, body);
      case "GET /v1/registrations" -> authed(exchange, () -> registrations);
      case "PUT /v1/registrations" ->
          authed(
              exchange,
              () -> {
                registrations = body;
                return body;
              });
      default -> FakeMojang.respond(exchange, 404, "{\"error\":\"not_found\",\"message\":\"\"}");
    }
  }

  private void challenge(HttpExchange exchange, String body) throws IOException {
    if (!protocolOk(body)) {
      FakeMojang.respond(exchange, 426, Fixtures.contract("error-update-required.json"));
      return;
    }
    String serverId = HexFormat.of().formatHex(randomBytes(20));
    challenges.add(serverId);
    JsonObject response = new JsonObject();
    response.addProperty("serverId", serverId);
    response.addProperty("expiresAt", Instant.now().plusSeconds(30).toString());
    FakeMojang.respond(exchange, 200, response.toString());
  }

  private void login(HttpExchange exchange, String body) throws IOException {
    if (!protocolOk(body)) {
      FakeMojang.respond(exchange, 426, Fixtures.contract("error-update-required.json"));
      return;
    }
    JsonObject request = JsonParser.parseString(body).getAsJsonObject();
    String username = request.get("username").getAsString();
    String serverId = request.get("serverId").getAsString();
    // One use per serverId, like the real server.
    if (!challenges.remove(serverId)) {
      FakeMojang.respond(
          exchange,
          401,
          "{\"error\":\"challenge_invalid\",\"message\":\"The login challenge is unknown, used or"
              + " expired. Try again.\"}");
      return;
    }
    JsonObject profile = hasJoined(username, serverId);
    if (profile == null) {
      FakeMojang.respond(exchange, 401, Fixtures.contract("error-login-failed.json"));
      return;
    }
    String token = HexFormat.of().formatHex(randomBytes(32));
    issuedTokens.add(token);
    String id = profile.get("id").getAsString();
    String uuid = id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5");
    JsonObject player = new JsonObject();
    player.addProperty("uuid", uuid);
    player.addProperty("name", profile.get("name").getAsString());
    sessions.put(token, uuid);
    JsonObject response = new JsonObject();
    response.addProperty("token", token);
    response.addProperty("expiresAt", Instant.now().plusSeconds(86_400).toString());
    response.add("player", player);
    FakeMojang.respond(exchange, 200, response.toString());
  }

  private JsonObject hasJoined(String username, String serverId) throws IOException {
    URI uri =
        URI.create(
            mojangUrl
                + "/session/minecraft/hasJoined?username="
                + URLEncoder.encode(username, StandardCharsets.UTF_8)
                + "&serverId="
                + URLEncoder.encode(serverId, StandardCharsets.UTF_8));
    try {
      HttpResponse<String> response =
          http.send(
              HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
      return response.statusCode() == 200
          ? JsonParser.parseString(response.body()).getAsJsonObject()
          : null;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException(e);
    }
  }

  private interface Answer {
    String body();
  }

  private void authed(HttpExchange exchange, Answer answer) throws IOException {
    String header = exchange.getRequestHeaders().getFirst("Authorization");
    String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : "";
    if (!sessions.containsKey(token)) {
      FakeMojang.respond(exchange, 401, Fixtures.contract("error-unauthorized.json"));
      return;
    }
    FakeMojang.respond(exchange, 200, answer.body());
  }

  private static boolean protocolOk(String body) {
    JsonObject request = JsonParser.parseString(body).getAsJsonObject();
    return request.has("protocolVersion") && request.get("protocolVersion").getAsInt() == 1;
  }

  private static byte[] randomBytes(int count) {
    byte[] bytes = new byte[count];
    RANDOM.nextBytes(bytes);
    return bytes;
  }

  @Override
  public void close() {
    server.stop(0);
  }
}

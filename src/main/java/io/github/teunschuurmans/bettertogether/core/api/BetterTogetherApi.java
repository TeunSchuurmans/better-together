package io.github.teunschuurmans.bettertogether.core.api;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.ChallengeRequest;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.ChallengeResponse;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.ErrorResponse;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.LoginRequest;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.LoginResponse;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.Player;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.RegistrationList;
import java.io.IOException;

/**
 * Client for the Better Together API (US-05, US-06). Logs in through Mojang's hasJoined handshake
 * and keeps the Better Together session token in memory only. When the token has expired, a call
 * logs in again once and is repeated. Calls block, so run them off the render thread.
 */
public final class BetterTogetherApi {
  private static final Gson GSON = new Gson();

  private final String baseUrl;
  private final HttpTransport transport;
  private final SessionJoiner joiner;
  private volatile LoginResponse session;

  public BetterTogetherApi(String baseUrl, HttpTransport transport, SessionJoiner joiner) {
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.transport = transport;
    this.joiner = joiner;
  }

  /** Logs in: challenge, Minecraft's joinServer, then login. Replaces any current session. */
  public synchronized Player login() throws ApiException {
    session = null;
    ChallengeResponse challenge =
        call(
            "POST",
            "/v1/auth/challenge",
            new ChallengeRequest(ApiModels.PROTOCOL_VERSION),
            null,
            ChallengeResponse.class);
    String username = joiner.username();
    try {
      joiner.joinServer(challenge.serverId());
    } catch (Exception e) {
      throw new ApiException(
          0,
          "login_failed",
          "Minecraft could not confirm your account with Mojang. Restart the game and try again.",
          0);
    }
    LoginResponse response =
        call(
            "POST",
            "/v1/auth/login",
            new LoginRequest(ApiModels.PROTOCOL_VERSION, username, challenge.serverId()),
            null,
            LoginResponse.class);
    session = response;
    return response.player();
  }

  /** Forgets the session token. */
  public void logout() {
    session = null;
  }

  public boolean isLoggedIn() {
    return session != null;
  }

  /** The logged-in player, or null. */
  public Player player() {
    LoginResponse current = session;
    return current == null ? null : current.player();
  }

  /**
   * The Better Together session token for the live queue connection, logging in first when there is
   * none. Kept in memory only; never log it.
   */
  public String sessionToken() throws ApiException {
    LoginResponse current = session;
    if (current == null) {
      login();
      current = session;
    }
    return current.token();
  }

  /** The base URL of the server, for example {@code http://localhost:8080}. */
  public String baseUrl() {
    return baseUrl;
  }

  public Player me() throws ApiException {
    return authed("GET", "/v1/me", null, Player.class);
  }

  public RegistrationList registrations() throws ApiException {
    return authed("GET", "/v1/registrations", null, RegistrationList.class);
  }

  /** Replaces the player's whole registration list and returns what the server saved. */
  public RegistrationList saveRegistrations(RegistrationList list) throws ApiException {
    return authed("PUT", "/v1/registrations", list, RegistrationList.class);
  }

  private <T> T authed(String method, String path, Object body, Class<T> type) throws ApiException {
    LoginResponse current = session;
    if (current == null) {
      login();
      current = session;
    }
    try {
      return call(method, path, body, current.token(), type);
    } catch (ApiException e) {
      if (!"unauthorized".equals(e.code())) {
        throw e;
      }
    }
    // The session expired: log in again once and repeat the call (US-06).
    login();
    return call(method, path, body, session.token(), type);
  }

  private <T> T call(String method, String path, Object body, String token, Class<T> type)
      throws ApiException {
    HttpTransport.Response response;
    try {
      response =
          transport.send(method, baseUrl + path, body == null ? null : GSON.toJson(body), token);
    } catch (IOException e) {
      throw ApiException.offline("Better Together server is offline.", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw ApiException.offline("Interrupted.", e);
    }
    int status = response.status();
    if (status >= 200 && status < 300) {
      try {
        T parsed = GSON.fromJson(response.body(), type);
        if (parsed == null) {
          throw new JsonParseException("empty body");
        }
        return parsed;
      } catch (JsonParseException e) {
        throw ApiException.offline("Better Together server sent an unreadable answer.", e);
      }
    }
    throw error(status, response);
  }

  private static ApiException error(int status, HttpTransport.Response response) {
    ErrorResponse error = null;
    try {
      error = GSON.fromJson(response.body(), ErrorResponse.class);
    } catch (JsonParseException e) {
      // Not our error shape, for example a proxy page; fall through to a generic error.
    }
    String code = error != null && error.error() != null ? error.error() : "http_" + status;
    String message =
        error != null && error.message() != null
            ? error.message()
            : "Better Together server answered " + status + ".";
    return new ApiException(status, code, message, parseRetryAfter(response.retryAfter()));
  }

  private static long parseRetryAfter(String value) {
    if (value == null) {
      return 0;
    }
    try {
      return Math.max(0, Long.parseLong(value.trim()));
    } catch (NumberFormatException e) {
      return 0;
    }
  }
}

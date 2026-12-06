package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** US-05 and US-06 from the mod's side, against a scripted server. */
class BetterTogetherApiTest {
  private static final String SERVER_ID = "3f2a9c0d41e85b7769c0a1d2e3f405162738495a";
  private static final String CHALLENGE =
      "{\"serverId\":\"" + SERVER_ID + "\",\"expiresAt\":\"2026-12-06T21:30:30Z\"}";
  private static final String LOGIN =
      "{\"token\":\"tok-1\",\"expiresAt\":\"2026-12-07T21:30:05Z\","
          + "\"player\":{\"uuid\":\"00000000-0000-4000-8000-000000000001\",\"name\":\"Steve\"}}";
  private static final String LOGIN_2 = LOGIN.replace("tok-1", "tok-2");
  private static final String UNAUTHORIZED =
      "{\"error\":\"unauthorized\",\"message\":\"Session expired. Log in again.\"}";

  private final FakeTransport transport = new FakeTransport();
  private final List<String> joined = new ArrayList<>();
  private boolean joinFails;

  private final SessionJoiner joiner =
      new SessionJoiner() {
        @Override
        public String username() {
          return "Steve";
        }

        @Override
        public void joinServer(String serverId) throws Exception {
          if (joinFails) {
            throw new Exception("invalid session");
          }
          joined.add(serverId);
        }
      };

  private final BetterTogetherApi api =
      new BetterTogetherApi("http://localhost:8080/", transport, joiner);

  @Test
  void logsInWithChallengeJoinAndLogin() throws Exception {
    transport.answer(200, CHALLENGE).answer(200, LOGIN);

    ApiModels.Player player = api.login();

    assertEquals("Steve", player.name());
    assertEquals(List.of(SERVER_ID), joined);
    assertEquals("http://localhost:8080/v1/auth/challenge", transport.sent.get(0).url());
    assertEquals("{\"protocolVersion\":1}", transport.sent.get(0).body());
    assertEquals(
        "{\"protocolVersion\":1,\"username\":\"Steve\",\"serverId\":\"" + SERVER_ID + "\"}",
        transport.sent.get(1).body());
    assertNull(transport.sent.get(1).token());
    assertTrue(api.isLoggedIn());
  }

  @Test
  void sendsTheSessionTokenOnLaterCalls() throws Exception {
    transport
        .answer(200, CHALLENGE)
        .answer(200, LOGIN)
        .answer(200, "{\"uuid\":\"00000000-0000-4000-8000-000000000001\",\"name\":\"Steve\"}");

    api.me();

    assertEquals("tok-1", transport.sent.get(2).token());
    assertEquals("GET", transport.sent.get(2).method());
  }

  @Test
  void anExpiredSessionLogsInAgainOnceAndRepeatsTheCall() throws Exception {
    transport
        .answer(200, CHALLENGE)
        .answer(200, LOGIN)
        .answer(401, UNAUTHORIZED)
        .answer(200, CHALLENGE)
        .answer(200, LOGIN_2)
        .answer(200, "{\"registrations\":[]}");

    assertTrue(api.registrations().registrations().isEmpty());
    assertEquals("tok-2", transport.sent.get(5).token());
    assertEquals(6, transport.sent.size());
  }

  @Test
  void aSecondUnauthorizedIsNotRetriedForever() {
    transport
        .answer(200, CHALLENGE)
        .answer(200, LOGIN)
        .answer(401, UNAUTHORIZED)
        .answer(200, CHALLENGE)
        .answer(200, LOGIN_2)
        .answer(401, UNAUTHORIZED);

    ApiException e = assertThrows(ApiException.class, api::registrations);
    assertEquals("unauthorized", e.code());
  }

  @Test
  void whenMinecraftCannotJoinNoLoginIsSent() {
    joinFails = true;
    transport.answer(200, CHALLENGE);

    ApiException e = assertThrows(ApiException.class, api::login);

    assertEquals("login_failed", e.code());
    assertEquals(1, transport.sent.size());
    assertFalse(api.isLoggedIn());
  }

  @Test
  void serverErrorsKeepTheirCodeMessageAndRetryAfter() {
    transport.answer(429, "{\"error\":\"rate_limited\",\"message\":\"Too many requests.\"}", "42");

    ApiException e = assertThrows(ApiException.class, api::login);

    assertEquals(429, e.status());
    assertEquals("rate_limited", e.code());
    assertEquals("Too many requests.", e.getMessage());
    assertEquals(42, e.retryAfterSeconds());
  }

  @Test
  void anOldModIsToldToUpdate() {
    transport.answer(426, "{\"error\":\"update_required\",\"message\":\"Please update the mod.\"}");

    ApiException e = assertThrows(ApiException.class, api::login);

    assertTrue(e.isUpdateRequired());
  }

  @Test
  void anUnreachableServerIsOffline() {
    transport.fail();

    ApiException e = assertThrows(ApiException.class, api::login);

    assertTrue(e.isOffline());
    assertEquals(0, e.status());
  }

  @Test
  void aNonJsonErrorStillGivesAnError() {
    transport.answer(502, "<html>Bad gateway</html>");

    ApiException e = assertThrows(ApiException.class, api::login);

    assertEquals("http_502", e.code());
    assertTrue(e.isOffline());
  }

  @Test
  void savesRegistrationsAsTheContractExpects() throws Exception {
    transport
        .answer(200, CHALLENGE)
        .answer(200, LOGIN)
        .answer(
            200, "{\"registrations\":[{\"category\":\"VANGUARD\",\"shaftTypes\":[\"VANGUARD\"]}]}");

    ApiModels.RegistrationList saved =
        api.saveRegistrations(
            new ApiModels.RegistrationList(
                List.of(
                    new ApiModels.Registration(
                        ShaftCategory.VANGUARD, List.of(ShaftType.VANGUARD), Map.of()))));

    assertEquals("PUT", transport.sent.get(2).method());
    assertEquals(
        "{\"registrations\":[{\"category\":\"VANGUARD\",\"shaftTypes\":[\"VANGUARD\"],"
            + "\"minCorpses\":{}}]}",
        transport.sent.get(2).body());
    assertEquals(ShaftType.VANGUARD, saved.registrations().get(0).shaftTypes().get(0));
  }

  @Test
  void theTokenNeverShowsUpInToString() throws Exception {
    transport.answer(200, CHALLENGE).answer(200, LOGIN);
    api.login();

    String text =
        new com.google.gson.Gson().fromJson(LOGIN, ApiModels.LoginResponse.class).toString();
    assertFalse(text.contains("tok-1"));
  }
}

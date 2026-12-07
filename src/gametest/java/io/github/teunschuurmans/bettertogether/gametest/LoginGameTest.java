package io.github.teunschuurmans.bettertogether.gametest;

import io.github.teunschuurmans.bettertogether.client.GameTestLogin;
import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.Player;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.Registration;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels.RegistrationList;
import io.github.teunschuurmans.bettertogether.core.api.BetterTogetherApi;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Login through the real game session (US-05, US-06) against {@link FakeMojang} and {@link
 * FakeBackend}: the mod's own API client calls Minecraft's real {@code joinServer}, which authlib
 * sends to the fake session server; the backend confirms it with {@code hasJoined}. Also checks
 * that no session token reaches the log.
 *
 * <p>With {@code BT_E2E_BACKEND_URL} set (the server repo's nightly full-stack run) the same steps
 * run against the real backend in Docker, which calls this game's fake Mojang on {@code
 * BT_E2E_MOJANG_PORT}. Steps only the fake backend can do are skipped there.
 */
@SuppressWarnings("UnstableApiUsage")
public class LoginGameTest implements FabricClientGameTest {

  @Override
  public void runTest(ClientGameTestContext context) {
    FakeMojang mojang = FakeMojang.get();
    mojang.reset();
    // Full-stack run (nightly, server repo): the real backend in Docker instead of the fake.
    String realBackend = System.getenv("BT_E2E_BACKEND_URL");
    boolean fullStack = realBackend != null && !realBackend.isBlank();
    try (FakeBackend backend = fullStack ? null : new FakeBackend(mojang.url());
        LogCapture log = LogCapture.attach()) {
      String backendUrl = fullStack ? realBackend.trim() : backend.url();
      BetterTogetherApi api = context.computeOnClient(c -> GameTestLogin.api(c, backendUrl));
      String name = context.computeOnClient(c -> c.getUser().getName());
      String profileId =
          context.computeOnClient(c -> c.getUser().getProfileId().toString().replace("-", ""));

      // Minecraft's own auth library reaches the fake (fails here with the real cause if not).
      context.runOnClient(
          c -> {
            try {
              c.services()
                  .sessionService()
                  .joinServer(c.getUser().getProfileId(), c.getUser().getAccessToken(), "probe");
            } catch (Exception e) {
              throw new AssertionError("Minecraft's joinServer did not reach the fake Mojang", e);
            }
          });
      check(
          mojang.joins().size() == 1 && mojang.joins().get(0).serverId().equals("probe"),
          "The fake Mojang did not see the probe join: " + mojang.joins());
      mojang.reset();

      // US-05: challenge, Minecraft's joinServer through authlib, then login.
      Player player = call(api::login);
      check(name.equals(player.name()), "Logged in as " + player.name() + ", expected " + name);
      check(
          profileId.equals(player.uuid().replace("-", "")),
          "Logged in with uuid " + player.uuid() + ", expected " + profileId);
      check(mojang.joins().size() == 1, "Expected one join at Mojang, got " + mojang.joins());
      check(
          mojang.joins().get(0).profileId().equals(profileId),
          "Mojang saw the wrong profile: " + mojang.joins());

      // US-05: registrations round trip with the session token.
      check(call(api::registrations).registrations().isEmpty(), "Expected no registrations yet");
      RegistrationList saved =
          new RegistrationList(
              List.of(
                  new Registration(
                      ShaftCategory.GEMSTONE_ORE,
                      List.of(ShaftType.ONYX_1),
                      Map.of(CorpseType.LAPIS, 2))));
      check(saved.equals(call(() -> api.saveRegistrations(saved))), "Save did not echo the list");
      check(saved.equals(call(api::registrations)), "Registrations did not survive a reload");

      // US-06: an expired session logs in again once and repeats the call. Only the fake can
      // expire sessions on demand; the real backend's expiry is covered by its own tests.
      if (!fullStack) {
        backend.expireSessions();
        check(saved.equals(call(api::registrations)), "No re-login after the session expired");
        long logins = backend.calls().stream().filter("POST /v1/auth/login"::equals).count();
        check(logins == 2, "Expected 2 logins after expiry, got " + logins);
      }

      // Mojang refusing the join gives the player a clear error and no session.
      mojang.setJoinStatus(503);
      try {
        api.login();
        throw new AssertionError("Login succeeded although Mojang refused the join");
      } catch (ApiException e) {
        check("login_failed".equals(e.code()), "Expected login_failed, got " + e.code());
      }
      check(!api.isLoggedIn(), "Still logged in after a failed login");

      // Safety: session tokens are kept in memory only, never logged.
      if (!fullStack) {
        for (String token : backend.issuedTokens()) {
          check(!log.anyContains(token), "A session token was written to the log");
        }
      }
    } finally {
      mojang.reset();
    }
  }

  private interface Call<T> {
    T run() throws ApiException;
  }

  private static <T> T call(Call<T> call) {
    try {
      return call.run();
    } catch (ApiException e) {
      throw new AssertionError("API call failed: " + e.code() + " " + e.getMessage(), e);
    }
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }
}

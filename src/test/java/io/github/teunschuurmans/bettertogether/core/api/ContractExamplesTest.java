package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Parses the API examples from the server repo (api/examples/, copied to test resources under
 * contract/) into the mod's models. When the server's contract changes, copy the new examples here;
 * a mismatch then fails this test.
 */
class ContractExamplesTest {
  private static final Gson GSON = new Gson();

  private static String read(String name) throws IOException {
    try (InputStream in = ContractExamplesTest.class.getResourceAsStream("/contract/" + name)) {
      assertNotNull(in, name);
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  @Test
  void requestsTheModSendsMatchTheExamples() throws IOException {
    assertEquals(
        JsonParser.parseString(read("challenge-request.json")),
        JsonParser.parseString(
            GSON.toJson(new ApiModels.ChallengeRequest(ApiModels.PROTOCOL_VERSION))));
    ApiModels.LoginRequest login =
        GSON.fromJson(read("login-request.json"), ApiModels.LoginRequest.class);
    assertEquals(ApiModels.PROTOCOL_VERSION, login.protocolVersion());
    assertEquals(
        JsonParser.parseString(read("login-request.json")),
        JsonParser.parseString(GSON.toJson(login)));
  }

  @Test
  void parsesAuthResponses() throws IOException {
    ApiModels.ChallengeResponse challenge =
        GSON.fromJson(read("challenge-response.json"), ApiModels.ChallengeResponse.class);
    assertTrue(challenge.serverId().matches("[0-9a-f]{40}"));
    assertNotNull(challenge.expiresAt());

    ApiModels.LoginResponse login =
        GSON.fromJson(read("login-response.json"), ApiModels.LoginResponse.class);
    assertNotNull(login.token());
    assertNotNull(login.expiresAt());
    assertEquals("ExamplePlayer", login.player().name());

    ApiModels.Player player = GSON.fromJson(read("player.json"), ApiModels.Player.class);
    assertEquals("00000000-0000-4000-8000-000000000001", player.uuid());
  }

  @Test
  void parsesAndWritesRegistrationsLikeTheServer() throws IOException {
    String json = read("registrations.json");
    ApiModels.RegistrationList list = GSON.fromJson(json, ApiModels.RegistrationList.class);

    assertEquals(3, list.registrations().size());
    ApiModels.Registration gemOre = list.registrations().get(2);
    assertEquals(ShaftCategory.GEMSTONE_ORE, gemOre.category());
    assertEquals(ShaftType.ONYX_1, gemOre.shaftTypes().get(0));
    assertEquals(java.util.Map.of(CorpseType.LAPIS, 2), gemOre.minCorpses());
    for (ApiModels.Registration r : list.registrations()) {
      assertTrue(r.shaftTypes().stream().allMatch(t -> t != null && t.category() == r.category()));
    }
    // Writing it back gives the same JSON, so the server reads what the mod sends.
    assertEquals(JsonParser.parseString(json), JsonParser.parseString(GSON.toJson(list)));
  }

  @Test
  void parsesEveryErrorExample() throws IOException {
    for (String name :
        new String[] {
          "error-login-failed.json",
          "error-unauthorized.json",
          "error-update-required.json",
          "error-duplicate-shaft-type.json"
        }) {
      ApiModels.ErrorResponse error = GSON.fromJson(read(name), ApiModels.ErrorResponse.class);
      assertNotNull(error.error(), name);
      assertNotNull(error.message(), name);
    }
  }
}

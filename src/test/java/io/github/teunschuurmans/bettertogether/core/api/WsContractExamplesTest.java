package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Parses the server's WebSocket examples (api/examples/ws-*.json, copied under contract/) and
 * checks the messages the mod sends match them exactly.
 */
class WsContractExamplesTest {
  private static final Gson GSON = new Gson();

  private static String read(String name) throws IOException {
    try (InputStream in = WsContractExamplesTest.class.getResourceAsStream("/contract/" + name)) {
      assertNotNull(in, name);
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static void assertSameJson(String example, Object message) throws IOException {
    assertEquals(
        JsonParser.parseString(read(example)),
        JsonParser.parseString(GSON.toJson(message)),
        example);
  }

  @Test
  void messagesTheModSendsMatchTheExamples() throws IOException {
    assertSameJson("ws-hello.json", new WsModels.Hello(ApiModels.PROTOCOL_VERSION));
    assertSameJson("ws-set-paused.json", new WsModels.SetPaused(true));
    assertSameJson(
        "ws-sighting.json",
        new WsModels.Sighting(
            ShaftType.ONYX_1, "m119AB", Map.of(CorpseType.LAPIS, 2, CorpseType.TUNGSTEN, 1)));
    assertSameJson("ws-left-shaft.json", new WsModels.LeftShaft());
    assertSameJson("ws-invite-sent.json", new WsModels.InviteSent("Waiter_1"));
    assertSameJson("ws-invite-seen.json", new WsModels.InviteSeen("Finder_1"));
    assertSameJson("ws-party-joined.json", new WsModels.PartyJoined("Finder_1"));
    assertSameJson("ws-member-joined.json", new WsModels.MemberJoined("Waiter_1"));
  }

  @Test
  void parsesEveryServerMessage() throws IOException {
    WsModels.Welcome welcome = GSON.fromJson(read("ws-welcome.json"), WsModels.Welcome.class);
    assertEquals(1, welcome.protocolVersion());
    assertFalse(welcome.paused());

    WsModels.Queues queues = GSON.fromJson(read("ws-queues.json"), WsModels.Queues.class);
    assertEquals(2, queues.queues().size());
    assertEquals("ONYX", queues.queues().get(0).queue());
    assertEquals(3, queues.queues().get(0).position());
    assertEquals(7, queues.queues().get(0).size());
    assertEquals("INVITE_PENDING", queues.queues().get(1).status());

    WsModels.Offers offers = GSON.fromJson(read("ws-offers.json"), WsModels.Offers.class);
    assertEquals(ShaftType.VANGUARD, offers.shaftType());
    assertEquals(3, offers.slots());
    assertTrue(offers.waiters().get(0).invited());
    assertEquals("Waiter_2", offers.waiters().get(1).name());

    WsModels.Invited invited = GSON.fromJson(read("ws-invited.json"), WsModels.Invited.class);
    assertEquals("Finder_1", invited.finder());
    assertEquals(ShaftType.VANGUARD, invited.shaftType());
    assertNotNull(invited.expiresAt());

    WsModels.Error error = GSON.fromJson(read("ws-error.json"), WsModels.Error.class);
    assertEquals("not_offered", error.error());
  }

  @Test
  void aPausedQueueHasNoPosition() {
    WsModels.QueueEntry entry =
        GSON.fromJson(
            "{\"queue\":\"VANGUARD\",\"size\":2,\"status\":\"PAUSED\"}", WsModels.QueueEntry.class);
    assertNull(entry.position());
  }

  @Test
  void everyQueueKeyOfTheModIsOneTheServerKnows() throws IOException {
    String queues = read("ws-queues.json");
    assertTrue(queues.contains(ShaftType.ONYX_1.queueKey()));
    assertEquals("ONYX", ShaftType.ONYX_2.queueKey());
    assertEquals("RUBY_CRYSTAL", ShaftType.RUBY_CRYSTAL.queueKey());
    assertEquals("LITTLEFOOTS_DEN", ShaftType.LITTLEFOOTS_DEN.queueKey());
    assertEquals(24, Arrays.stream(ShaftType.values()).map(ShaftType::queueKey).distinct().count());
  }

  @Test
  void everyScreenRowKnowsItsQueue() {
    for (ShaftChoice choice : ShaftChoice.all()) {
      assertTrue(choice.queueKey().matches("[A-Z_]+"), choice.name());
    }
    assertTrue(
        ShaftChoice.all().stream()
            .anyMatch(c -> c.name().equals("Jade") && c.queueKey().equals("JADE")));
    assertEquals(24, ShaftChoice.all().stream().map(ShaftChoice::queueKey).distinct().count());
  }

  @Test
  void parsesTheTooManyQueuesError() throws IOException {
    ApiModels.ErrorResponse error =
        GSON.fromJson(read("error-too-many-queues.json"), ApiModels.ErrorResponse.class);
    assertEquals("invalid_registration", error.error());
  }
}

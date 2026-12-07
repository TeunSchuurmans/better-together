package io.github.teunschuurmans.bettertogether.gametest;

import java.util.List;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

/**
 * Checks the mock party system itself (MT-4), so M3 and M4 scenarios can rely on it: a typed {@code
 * /p invite} reaches the mock exactly once, a fake waiter can accept, unknown names are refused,
 * and unanswered invites expire. Here the test plays the player who types the command; the mod
 * itself still sends nothing.
 */
@SuppressWarnings("UnstableApiUsage")
public class PartyMockGameTest implements FabricClientGameTest {
  private static final int TIMEOUT_TICKS = 100;

  @Override
  public void runTest(ClientGameTestContext context) {
    Properties properties = new Properties();
    properties.setProperty("online-mode", "false");

    try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
        TestDedicatedServerConnection connection = server.connect();
        LogCapture log = LogCapture.attach()) {
      connection.waitForChunksRender();
      server.runOnServer(
          s -> {
            MockParty.reset();
            MockParty.addFakePlayer("Waiter1");
            MockParty.addFakePlayer("Waiter2");
          });
      ChatRecorder.clear();
      log.clear();

      // Invite and accept.
      sendCommand(context, "p invite Waiter1");
      context.waitFor(
          client -> log.anyContains("Player0 invited Waiter1 to the party!"), TIMEOUT_TICKS);
      assertEquals(List.of("/p invite Waiter1"), ChatRecorder.sent(), "commands sent");
      assertEquals(
          List.of("Player0 has invited you to join their party!"),
          server.computeOnServer(s -> MockParty.inbox("Waiter1")),
          "what Waiter1 saw");

      boolean accepted =
          server.computeOnServer(s -> MockParty.acceptAsFake(s, "Waiter1", "Player0"));
      if (!accepted) {
        throw new AssertionError("Waiter1 could not accept the invite");
      }
      context.waitFor(client -> log.anyContains("Waiter1 joined the party."), TIMEOUT_TICKS);

      // A name nobody has.
      sendCommand(context, "p invite Nobody");
      context.waitFor(
          client -> log.anyContains("Couldn't find a player with that name!"), TIMEOUT_TICKS);

      // An invite nobody answers expires.
      server.runOnServer(s -> MockParty.setExpiryTicks(40));
      sendCommand(context, "p invite Waiter2");
      context.waitFor(
          client -> log.anyContains("The party invite to Waiter2 has expired"), TIMEOUT_TICKS);
      boolean lateAccept =
          server.computeOnServer(s -> MockParty.acceptAsFake(s, "Waiter2", "Player0"));
      if (lateAccept) {
        throw new AssertionError("An expired invite could still be accepted");
      }

      assertEquals(
          List.of("/p invite Waiter1", "/p invite Nobody", "/p invite Waiter2"),
          ChatRecorder.sent(),
          "commands sent in total");
      context.takeScreenshot("party-mock");
      server.runOnServer(s -> MockParty.reset());
    }
  }

  private static void sendCommand(ClientGameTestContext context, String command) {
    context.runOnClient(client -> client.player.connection.sendCommand(command));
  }

  private static void assertEquals(Object expected, Object actual, String what) {
    if (!expected.equals(actual)) {
      throw new AssertionError(what + ": expected " + expected + " but was " + actual);
    }
  }
}

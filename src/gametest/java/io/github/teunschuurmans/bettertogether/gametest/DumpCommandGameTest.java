package io.github.teunschuurmans.bettertogether.gametest;

import java.util.List;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

/**
 * Scenario S4 of the test bed (US-04) and the "never sends chat or commands" safety rule: the mod's
 * own {@code /bettertogether} and {@code /bt} commands run on the client only, and the mock server
 * receives nothing from them. A plain {@code /help} proves the recorder does see what really
 * reaches the server.
 */
@SuppressWarnings("UnstableApiUsage")
public class DumpCommandGameTest implements FabricClientGameTest {
  private static final List<String> MOD_COMMANDS =
      List.of(
          "bettertogether dump",
          "bettertogether status",
          "bettertogether hud off",
          "bettertogether hud on");

  @Override
  public void runTest(ClientGameTestContext context) {
    Properties properties = new Properties();
    properties.setProperty("online-mode", "false");

    try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
        TestDedicatedServerConnection connection = server.connect();
        LogCapture log = LogCapture.attach()) {
      connection.waitForChunksRender();
      MockHypixel hypixel = new MockHypixel(server);
      hypixel.showSidebar(Fixtures.lines("scoreboard/onyx-1.txt"));
      hypixel.showTabList(Fixtures.lines("tablist/jasper-1.txt"));
      context.waitFor(client -> log.contains("Entered Onyx 1 mineshaft"), 100);

      ChatRecorder.clear();
      log.clear();
      for (String command : MOD_COMMANDS) {
        context.runOnClient(client -> client.player.connection.sendCommand(command));
        context.waitTicks(5);
        if (command.endsWith("dump")) {
          context.takeScreenshot("dump-command");
        }
      }
      context.waitTicks(20);
      // The dump lands in the player's own chat, which the client also writes to its log.
      for (String expected :
          List.of("Shaft code: ONYX_1", "Parsed type: Onyx 1 (gem/ore)", "Umber 1 · Tungsten 1")) {
        if (!log.anyContains(expected)) {
          throw new AssertionError("Dump output is missing '" + expected + "'");
        }
      }
      if (log.anyContains("queue HUD moved") || log.anyContains("queue HUD on")) {
        throw new AssertionError("HUD commands still print a message");
      }

      // The short /bt alias runs the same commands, and messages carry the prefix.
      log.clear();
      for (String command : List.of("bt status", "bt dump")) {
        context.runOnClient(client -> client.player.connection.sendCommand(command));
        context.waitTicks(5);
      }
      context.waitTicks(20);
      context.takeScreenshot("chat-prefix");
      for (String expected :
          List.of(
              "[\uE000 BetterTogether] Better Together dump", "[\uE000 BetterTogether] Status: ")) {
        if (!log.anyContains(expected)) {
          throw new AssertionError("Chat is missing '" + expected + "'");
        }
      }

      // /bt gui opens the HUD editor (US-26) and it stays open after the chat screen closes.
      context.runOnClient(client -> client.player.connection.sendCommand("bt gui"));
      context.waitFor(
          client ->
              client.gui.screen() != null
                  && client
                      .gui
                      .screen()
                      .getTitle()
                      .getString()
                      .equals("Better Together HUD editor"),
          40);
      context.waitTicks(5);
      context.runOnClient(client -> client.gui.screen().onClose());
      context.waitTicks(2);

      if (!ChatRecorder.sent().isEmpty()) {
        throw new AssertionError(
            "Better Together commands reached the server: " + ChatRecorder.sent());
      }

      // Positive control: a command the mod doesn't own does reach the server and is recorded.
      context.runOnClient(client -> client.player.connection.sendCommand("help"));
      context.waitFor(client -> ChatRecorder.sent().contains("/help"), 100);
    }
  }
}

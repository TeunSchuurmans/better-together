package io.github.teunschuurmans.bettertogether.gametest;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Smoke test for the test bed (MT-1): the client with Better Together loaded starts a dedicated
 * server inside the test JVM, joins it in offline mode and renders the world. Later tests turn this
 * server into the mock Hypixel server.
 */
@SuppressWarnings("UnstableApiUsage")
public class DedicatedServerJoinGameTest implements FabricClientGameTest {
  @Override
  public void runTest(ClientGameTestContext context) {
    if (!FabricLoader.getInstance().isModLoaded(BetterTogetherClient.MOD_ID)) {
      throw new AssertionError("Better Together is not loaded in the test client");
    }

    Properties serverProperties = new Properties();
    // Test players have no Mojang accounts, so the test server never asks Mojang about them.
    serverProperties.setProperty("online-mode", "false");

    try (TestDedicatedServerContext server = context.worldBuilder().createServer(serverProperties);
        TestDedicatedServerConnection connection = server.connect()) {
      connection.waitForChunksRender();

      boolean inWorld = context.computeOnClient(client -> client.player != null);
      if (!inWorld) {
        throw new AssertionError("Client did not spawn on the test server");
      }
      int playersOnServer = server.computeOnServer(s -> s.getPlayerList().getPlayerCount());
      if (playersOnServer != 1) {
        throw new AssertionError("Expected 1 player on the test server, found " + playersOnServer);
      }

      context.takeScreenshot("dedicated-server-join");
    }
  }
}

package io.github.teunschuurmans.bettertogether.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/**
 * Stops {@link FakeMojang} when the game shuts down; its HTTP thread would otherwise keep the JVM
 * alive until Minecraft's shutdown watchdog crashes the run.
 */
public final class MockMojangClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    ClientLifecycleEvents.CLIENT_STOPPING.register(client -> FakeMojang.stopIfRunning());
  }
}

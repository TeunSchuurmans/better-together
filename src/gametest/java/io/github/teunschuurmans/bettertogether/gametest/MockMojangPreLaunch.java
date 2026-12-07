package io.github.teunschuurmans.bettertogether.gametest;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Starts {@link FakeMojang} before Minecraft creates its authentication service and points authlib
 * at it through authlib's own {@code minecraft.api.discovery.host} system property. Only the game
 * test run loads this; the mod itself never changes where Minecraft logs in.
 */
public final class MockMojangPreLaunch implements PreLaunchEntrypoint {
  @Override
  public void onPreLaunch() {
    // Minecraft 26.3 finds every Mojang service through one discovery document.
    System.setProperty("minecraft.api.discovery.host", FakeMojang.start().discoveryUrl());
  }
}

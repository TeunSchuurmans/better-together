package io.github.teunschuurmans.bettertogether.gametest;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Starts {@link FakeMojang} before Minecraft creates its authentication service and points
 * authlib's environment at it through authlib's own {@code minecraft.api.*} system properties. Only
 * the game test run loads this; the mod itself never changes where Minecraft logs in.
 */
public final class MockMojangPreLaunch implements PreLaunchEntrypoint {
  @Override
  public void onPreLaunch() {
    String url = FakeMojang.start().url();
    System.setProperty("minecraft.api.env", "custom");
    for (String host : new String[] {"auth", "account", "session", "services", "profiles"}) {
      System.setProperty("minecraft.api." + host + ".host", url);
    }
  }
}

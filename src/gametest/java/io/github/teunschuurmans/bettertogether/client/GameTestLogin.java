package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.BetterTogetherApi;
import io.github.teunschuurmans.bettertogether.core.api.JdkHttpTransport;
import net.minecraft.client.Minecraft;

/**
 * Test-only door to the mod's real API client wired to the game's real session, exactly as {@link
 * ApiService} builds it, but pointed at a server URL of the test's choice. Lives in the game test
 * source set, never in the mod jar.
 */
public final class GameTestLogin {
  private GameTestLogin() {}

  /** The mod's API client for {@code serverUrl}, joining through Minecraft's own session. */
  public static BetterTogetherApi api(Minecraft client, String serverUrl) {
    return new BetterTogetherApi(
        serverUrl, new JdkHttpTransport(), new MinecraftSessionJoiner(client));
  }
}

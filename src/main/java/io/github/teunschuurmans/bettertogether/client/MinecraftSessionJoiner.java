package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.SessionJoiner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

/**
 * The one place the mod touches the game's session: it hands it straight to Minecraft's own
 * authentication service, exactly like joining a multiplayer server does. The session is only
 * passed through to Mojang; this class never stores, logs or sends it anywhere else, and the Better
 * Together server never receives it.
 */
final class MinecraftSessionJoiner implements SessionJoiner {
  private final Minecraft client;

  MinecraftSessionJoiner(Minecraft client) {
    this.client = client;
  }

  @Override
  public String username() {
    return client.getUser().getName();
  }

  @Override
  public void joinServer(String serverId) throws Exception {
    User user = client.getUser();
    client
        .services()
        .sessionService()
        .joinServer(user.getProfileId(), user.getAccessToken(), serverId);
  }
}

package io.github.teunschuurmans.bettertogether.core.api;

/**
 * Tells Mojang that this player is joining "a server" with a given serverId, through Minecraft's
 * own authentication code. The implementation hands the game's session to Minecraft's built-in auth
 * library, which sends it to Mojang only; it is never read, stored, logged or sent to the Better
 * Together server.
 */
public interface SessionJoiner {

  /** The current player's Minecraft name. */
  String username();

  /**
   * Calls Minecraft's joinServer with {@code serverId}.
   *
   * @throws Exception when Mojang refuses (for example an offline-mode account)
   */
  void joinServer(String serverId) throws Exception;
}

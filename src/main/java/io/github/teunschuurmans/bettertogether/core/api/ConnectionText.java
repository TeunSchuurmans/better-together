package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;

/**
 * How the connection state reaches the player. Being offline is shown in the queue HUD and the
 * settings only, never in chat: the mod retries by itself and the game keeps working. Problems the
 * player must act on (an update, a failed login) still get one chat line.
 */
public final class ConnectionText {
  private static final int GREEN = 0x55FF55;
  private static final int GRAY = 0xAAAAAA;
  private static final int GOLD = 0xFFAA00;
  private static final int RED = 0xFF5555;

  /** One coloured status text, for the settings tab. */
  public record Label(String text, int color) {}

  private ConnectionText() {}

  /** The chat line for a failure, or null when the player does not need to act. */
  public static ChatLine failure(ApiException e) {
    return e.isOffline() ? null : ChatLine.error().text(e.getMessage()).build();
  }

  /** The chat line after recovering from {@code previous}, or null when that was only offline. */
  public static ChatLine recovered(ConnectionStatus.State previous) {
    return previous == ConnectionStatus.State.OFFLINE
        ? null
        : ChatLine.success().text("Back online.").build();
  }

  /** The status shown next to the server URL in the settings. */
  public static Label label(ConnectionStatus.State state, boolean live, boolean paused) {
    return switch (state) {
      case ONLINE ->
          !live
              ? new Label("Online", GREEN)
              : paused
                  ? new Label("Online, queue paused", GOLD)
                  : new Label("Online, live queue on", GREEN);
      case NOT_CONNECTED -> new Label("Not connected (logs in on Hypixel)", GRAY);
      case OFFLINE -> new Label("Offline, retrying by itself", GOLD);
      case UPDATE_REQUIRED -> new Label("Update required", RED);
      case LOGIN_FAILED -> new Label("Login failed", RED);
    };
  }
}

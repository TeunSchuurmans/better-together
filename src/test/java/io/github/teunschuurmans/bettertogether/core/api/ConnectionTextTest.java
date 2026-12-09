package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Offline stays out of chat; problems the player must fix still get a line. */
class ConnectionTextTest {
  @Test
  void offlineIsNotToldInChat() {
    assertNull(ConnectionText.failure(ApiException.offline("Server offline.", null)));
    assertNull(ConnectionText.recovered(ConnectionStatus.State.OFFLINE));
  }

  @Test
  void problemsToActOnAreToldInChat() {
    ApiException update = new ApiException(426, "update_required", "Please update.", 0);
    assertEquals("Please update.", ConnectionText.failure(update).plain());
    assertEquals(
        "Back online.", ConnectionText.recovered(ConnectionStatus.State.LOGIN_FAILED).plain());
  }

  @Test
  void settingsShowTheState() {
    assertEquals(
        "Offline, retrying by itself",
        ConnectionText.label(ConnectionStatus.State.OFFLINE, false, false).text());
    assertEquals(
        "Online, live queue on",
        ConnectionText.label(ConnectionStatus.State.ONLINE, true, false).text());
    assertEquals(
        "Online, queue paused",
        ConnectionText.label(ConnectionStatus.State.ONLINE, true, true).text());
  }
}

package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.api.ConnectionStatus.State;
import org.junit.jupiter.api.Test;

/** US-06: "offline" is reported once and retries back off. */
class ConnectionStatusTest {
  private final ConnectionStatus status = new ConnectionStatus();

  private static ApiException offline() {
    return new ApiException(0, ApiException.OFFLINE, "Better Together server is offline.", 0);
  }

  @Test
  void reportsOfflineOncePerOutage() {
    assertTrue(status.onFailure(offline(), 0));
    assertFalse(status.onFailure(offline(), 10_000));
    assertEquals(State.OFFLINE, status.state());
    assertEquals("Better Together server is offline.", status.message());
  }

  @Test
  void backsOffExponentiallyUpToFiveMinutes() {
    status.onFailure(offline(), 0);
    assertFalse(status.mayRetry(4_999));
    assertTrue(status.mayRetry(5_000));

    status.onFailure(offline(), 5_000);
    assertFalse(status.mayRetry(14_999));
    assertTrue(status.mayRetry(15_000));

    for (int i = 0; i < 20; i++) {
      status.onFailure(offline(), 0);
    }
    assertTrue(status.mayRetry(ConnectionStatus.MAX_RETRY_MILLIS));
    assertFalse(status.mayRetry(ConnectionStatus.MAX_RETRY_MILLIS - 1));
  }

  @Test
  void retryAfterFromTheServerWins() {
    status.onFailure(new ApiException(503, "mojang_unavailable", "Mojang down", 60), 0);
    assertFalse(status.mayRetry(59_999));
    assertTrue(status.mayRetry(60_000));
  }

  @Test
  void recoveringIsReportedAndResetsTheBackoff() {
    assertFalse(status.onSuccess());
    status.onFailure(offline(), 0);

    assertTrue(status.onSuccess());
    assertEquals(State.ONLINE, status.state());
    assertTrue(status.mayRetry(0));
  }

  @Test
  void anOutdatedModNeverRetriesByItself() {
    status.onFailure(new ApiException(426, "update_required", "Please update.", 0), 0);
    assertEquals(State.UPDATE_REQUIRED, status.state());
    assertFalse(status.mayRetry(Long.MAX_VALUE));
  }

  @Test
  void refusedRequestsDoNotChangeTheConnection() {
    status.onSuccess();
    assertFalse(status.onFailure(new ApiException(400, "invalid_registration", "no", 0), 0));
    assertEquals(State.ONLINE, status.state());
  }

  @Test
  void loginFailuresAreTheirOwnState() {
    assertTrue(status.onFailure(new ApiException(401, "login_failed", "Mojang said no", 0), 0));
    assertEquals(State.LOGIN_FAILED, status.state());
  }
}

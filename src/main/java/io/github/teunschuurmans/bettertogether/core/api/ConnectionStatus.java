package io.github.teunschuurmans.bettertogether.core.api;

/**
 * Whether the mod can reach Better Together, with backoff between retries (US-06). Each state
 * change is reported once, so the player sees "offline" one time per outage, not every retry.
 */
public final class ConnectionStatus {
  static final long FIRST_RETRY_MILLIS = 5_000;
  static final long MAX_RETRY_MILLIS = 5 * 60_000;

  /** What the player is told. */
  public enum State {
    NOT_CONNECTED,
    ONLINE,
    OFFLINE,
    UPDATE_REQUIRED,
    LOGIN_FAILED
  }

  private State state = State.NOT_CONNECTED;
  private int failures;
  private long nextAttemptMillis;
  private String message = "";

  public synchronized State state() {
    return state;
  }

  /** The server's or the mod's message for the current state; empty when online. */
  public synchronized String message() {
    return message;
  }

  /**
   * Records a successful call.
   *
   * @return true when the mod recovered from a failure, so the player can be told it is back
   */
  public synchronized boolean onSuccess() {
    boolean recovered = state != State.ONLINE && state != State.NOT_CONNECTED;
    state = State.ONLINE;
    failures = 0;
    nextAttemptMillis = 0;
    message = "";
    return recovered;
  }

  /**
   * Records a failed call and schedules the next attempt.
   *
   * @return true when the state changed, so the player should be told once
   */
  public synchronized boolean onFailure(ApiException e, long nowMillis) {
    State next;
    if (e.isUpdateRequired()) {
      next = State.UPDATE_REQUIRED;
    } else if (e.isOffline()) {
      next = State.OFFLINE;
    } else if ("login_failed".equals(e.code()) || "challenge_invalid".equals(e.code())) {
      next = State.LOGIN_FAILED;
    } else {
      // A refused request (bad input, rate limit) says nothing about the connection.
      return false;
    }
    failures++;
    long delay =
        e.retryAfterSeconds() > 0
            ? e.retryAfterSeconds() * 1000
            : Math.min(MAX_RETRY_MILLIS, FIRST_RETRY_MILLIS << Math.min(failures - 1, 16));
    nextAttemptMillis = nowMillis + delay;
    boolean changed = next != state;
    state = next;
    message = e.getMessage();
    return changed;
  }

  /** Whether an automatic retry may run now. An outdated mod never retries by itself. */
  public synchronized boolean mayRetry(long nowMillis) {
    return state != State.UPDATE_REQUIRED && nowMillis >= nextAttemptMillis;
  }
}

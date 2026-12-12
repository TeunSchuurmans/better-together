package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * The state of the live queue connection, without the game: whether to connect now, the latest
 * places from the server, and what to tell the player when the connection ends. The game glue
 * connects the {@link QueueSocket} when {@link #beginConnect} says so and reports back with {@link
 * #connected} or {@link #connectFailed}.
 */
public final class LiveQueue implements QueueSocket.Events {
  /** First wait before connecting again after a failure; doubles up to {@link #MAX_RETRY_MS}. */
  static final long FIRST_RETRY_MS = 5_000;

  static final long MAX_RETRY_MS = 60_000;

  /** What the game does with changes. Called on a background thread. */
  public interface Listener {
    /** The HUD places or the connection state changed. */
    void changed();

    /** The connection failed or ended; the connection status decides whether to tell. */
    void failed(ApiException e);

    /** A line for the player's own chat. */
    void tell(ChatLine line);

    /** The server welcomed the mod: send what it needs to know again, such as the shaft. */
    default void welcomed() {}

    /** The waiters the player, as a finder, may invite now. */
    default void offers(WsModels.Offers offers) {}

    /** A finder invites the player, as a waiter. */
    default void invited(WsModels.Invited invited) {}
  }

  private final Listener listener;
  private final LongSupplier clock;

  private boolean wanted;
  private boolean stopped;
  private boolean connecting;
  private boolean closedWhileConnecting;
  private boolean open;
  private volatile boolean welcomed;
  private volatile boolean paused;
  private volatile WsModels.Queues queues;
  private volatile Integer points;
  private int failures;
  private long nextAttemptMs;

  public LiveQueue(Listener listener, LongSupplier clock) {
    this.listener = listener;
    this.clock = clock;
  }

  /** The player joined Hypixel: keep a connection open from now on. */
  public synchronized void start() {
    wanted = true;
    stopped = false;
  }

  /** The player left Hypixel: stop connecting. The caller closes the socket. */
  public synchronized void stop() {
    wanted = false;
  }

  /** Forget the places of the old server after the server URL changed. */
  public synchronized void reset() {
    queues = null;
    paused = false;
    failures = 0;
    nextAttemptMs = 0;
  }

  /**
   * Whether to connect now. True at most once until {@link #connected} or {@link #connectFailed}.
   *
   * @param mayRetry whether the API connection status allows an automatic retry now
   */
  public synchronized boolean beginConnect(boolean loggedIn, boolean mayRetry) {
    if (!wanted
        || stopped
        || connecting
        || open
        || !loggedIn
        || !mayRetry
        || clock.getAsLong() < nextAttemptMs) {
      return false;
    }
    connecting = true;
    closedWhileConnecting = false;
    return true;
  }

  /** The socket connected and said hello. */
  public synchronized void connected() {
    connecting = false;
    open = !closedWhileConnecting;
  }

  /** The connection attempt failed; waits longer before each next try. */
  public synchronized void connectFailed() {
    connecting = false;
    open = false;
    scheduleRetry();
  }

  private void scheduleRetry() {
    failures++;
    nextAttemptMs =
        clock.getAsLong() + Math.min(MAX_RETRY_MS, FIRST_RETRY_MS << Math.min(failures - 1, 16));
  }

  /** Whether the server welcomed the mod, so the HUD shows live places. */
  public boolean live() {
    return welcomed;
  }

  public boolean paused() {
    return paused;
  }

  /** The player's points as the server last said, or null before it said. */
  public Integer points() {
    return points;
  }

  /** The queue HUD blocks for the player's registrations with the live places. */
  public List<QueueHud.Waiting> hud(ApiModels.RegistrationList registrations) {
    return QueueHud.from(registrations, queues, welcomed);
  }

  /** The message that flips pause, or null when not connected. */
  public WsModels.SetPaused togglePause() {
    return welcomed ? new WsModels.SetPaused(!paused) : null;
  }

  @Override
  public void onWelcome(WsModels.Welcome welcome) {
    synchronized (this) {
      failures = 0;
      nextAttemptMs = 0;
    }
    paused = welcome.paused();
    points = welcome.points();
    welcomed = true;
    listener.welcomed();
    listener.changed();
  }

  @Override
  public void onOffers(WsModels.Offers offers) {
    listener.offers(offers);
  }

  @Override
  public void onInvited(WsModels.Invited invited) {
    listener.invited(invited);
  }

  @Override
  public void onQueues(WsModels.Queues update) {
    queues = update;
    paused = update.paused();
    Integer before = points;
    if (update.points() != null) {
      points = update.points();
      // Points only go down when the player spends them on a shaft they joined.
      if (before != null && update.points() < before) {
        listener.tell(PointsText.used(before - update.points(), update.points()));
      }
    }
    listener.changed();
  }

  @Override
  public void onError(WsModels.Error error) {
    // update_required ends the connection and is told on close; a bad message is the mod's bug.
    if ("rate_limited".equals(error.error()) || "not_offered".equals(error.error())) {
      listener.tell(ChatLine.error().text(error.message()).build());
    }
  }

  @Override
  public void onClosed(QueueSocket.Closed why) {
    synchronized (this) {
      welcomed = false;
      open = false;
      if (connecting) {
        closedWhileConnecting = true;
      }
      switch (why) {
        case NETWORK -> scheduleRetry();
        case UPDATE_REQUIRED, REPLACED -> stopped = true;
        case BY_CLIENT -> {}
      }
    }
    switch (why) {
      case NETWORK -> listener.failed(ApiException.offline("Live queue connection lost.", null));
      case UPDATE_REQUIRED ->
          listener.failed(
              new ApiException(
                  426,
                  "update_required",
                  "Better Together needs an update to use the live queue.",
                  0));
      case REPLACED ->
          listener.tell(
              ChatLine.info()
                  .text("Your queue moved to another game. Rejoin Hypixel here to take it back.")
                  .build());
      case BY_CLIENT -> {}
    }
    listener.changed();
  }
}

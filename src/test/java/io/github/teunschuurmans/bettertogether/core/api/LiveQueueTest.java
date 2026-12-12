package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The live queue connects only on Hypixel, backs off after failures and shows live places. */
class LiveQueueTest {
  private long now = 1_000_000;
  private final List<ApiException> failures = new ArrayList<>();
  private final List<ChatLine> told = new ArrayList<>();
  private int changes;
  private int welcomes;
  private final List<WsModels.Offers> offers = new ArrayList<>();
  private final List<WsModels.Invited> invites = new ArrayList<>();
  private final LiveQueue live =
      new LiveQueue(
          new LiveQueue.Listener() {
            @Override
            public void changed() {
              changes++;
            }

            @Override
            public void failed(ApiException e) {
              failures.add(e);
            }

            @Override
            public void tell(ChatLine line) {
              told.add(line);
            }

            @Override
            public void welcomed() {
              welcomes++;
            }

            @Override
            public void offers(WsModels.Offers update) {
              offers.add(update);
            }

            @Override
            public void invited(WsModels.Invited invited) {
              invites.add(invited);
            }
          },
          () -> now);

  private void connect() {
    assertTrue(live.beginConnect(true, true));
    live.connected();
    live.onWelcome(new WsModels.Welcome("welcome", 1, false));
  }

  @Test
  void connectsOnlyAfterJoiningHypixelWhileLoggedIn() {
    assertFalse(live.beginConnect(true, true));
    live.start();
    assertFalse(live.beginConnect(false, true));
    assertFalse(live.beginConnect(true, false));
    assertTrue(live.beginConnect(true, true));
    assertFalse(live.beginConnect(true, true), "one attempt at a time");
  }

  @Test
  void doesNotConnectAgainWhileOpen() {
    live.start();
    connect();
    assertTrue(live.live());
    assertFalse(live.beginConnect(true, true));
  }

  @Test
  void waitsLongerAfterEachFailure() {
    live.start();
    assertTrue(live.beginConnect(true, true));
    live.connectFailed();
    now += LiveQueue.FIRST_RETRY_MS - 1;
    assertFalse(live.beginConnect(true, true));
    now += 1;
    assertTrue(live.beginConnect(true, true));
    live.connectFailed();
    now += LiveQueue.FIRST_RETRY_MS;
    assertFalse(live.beginConnect(true, true), "second wait is twice as long");
    now += LiveQueue.FIRST_RETRY_MS;
    assertTrue(live.beginConnect(true, true));
  }

  @Test
  void lostConnectionIsReportedAndRetried() {
    live.start();
    connect();
    live.onClosed(QueueSocket.Closed.NETWORK);

    assertFalse(live.live());
    assertTrue(failures.getFirst().isOffline());
    now += LiveQueue.FIRST_RETRY_MS;
    assertTrue(live.beginConnect(true, true));
  }

  @Test
  void closeDuringConnectLeavesItClosed() {
    live.start();
    assertTrue(live.beginConnect(true, true));
    live.onClosed(QueueSocket.Closed.NETWORK);
    live.connected();
    now += LiveQueue.FIRST_RETRY_MS;
    assertTrue(live.beginConnect(true, true));
  }

  @Test
  void stopsAfterUpdateRequiredOrReplaced() {
    live.start();
    connect();
    live.onClosed(QueueSocket.Closed.UPDATE_REQUIRED);
    assertTrue(failures.getFirst().isUpdateRequired());
    now += LiveQueue.MAX_RETRY_MS;
    assertFalse(live.beginConnect(true, true));

    live.start();
    connect();
    live.onClosed(QueueSocket.Closed.REPLACED);
    assertEquals(1, told.size());
    now += LiveQueue.MAX_RETRY_MS;
    assertFalse(live.beginConnect(true, true), "until the player rejoins Hypixel");
  }

  @Test
  void closingByClientTellsNothing() {
    live.start();
    connect();
    live.stop();
    live.onClosed(QueueSocket.Closed.BY_CLIENT);
    assertTrue(failures.isEmpty());
    assertTrue(told.isEmpty());
    assertFalse(live.beginConnect(true, true));
  }

  @Test
  void hudShowsLivePlacesOnlyWhileConnected() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    live.start();
    connect();
    live.onQueues(
        new WsModels.Queues(
            "queues", false, List.of(new WsModels.QueueEntry("VANGUARD", 2, 5, "WAITING"))));

    assertEquals("Queue: #2", live.hud(form.toList()).getFirst().lines().get(1));
    live.onClosed(QueueSocket.Closed.NETWORK);
    assertEquals("Status: offline", live.hud(form.toList()).getFirst().lines().get(2));
    assertTrue(changes >= 3);
  }

  @Test
  void pauseFlipsTheServersState() {
    assertNull(live.togglePause(), "not connected");
    live.start();
    connect();
    assertTrue(live.togglePause().paused());
    live.onQueues(new WsModels.Queues("queues", true, List.of()));
    assertFalse(live.togglePause().paused());
    assertEquals("set_paused", live.togglePause().type());
  }

  @Test
  void tellsRateLimitsButNotBadMessages() {
    live.onError(new WsModels.Error("error", "rate_limited", "Slow down."));
    live.onError(new WsModels.Error("error", "invalid_message", "Unknown type."));
    assertEquals(1, told.size());
  }

  @Test
  void passesWelcomesAndOffersOn() {
    live.start();
    connect();
    live.onOffers(new WsModels.Offers("offers", null, 1, List.of()));

    assertEquals(1, welcomes);
    assertEquals(1, offers.size());
    live.onInvited(new WsModels.Invited("invited", "Finder", null, "2026-12-08T21:00:00Z"));
    assertEquals(1, invites.size());
  }

  @Test
  void keepsThePointsTheServerSendsAndTellsWhenSomeWereUsed() {
    assertNull(live.points());
    live.start();
    assertTrue(live.beginConnect(true, true));
    live.connected();
    live.onWelcome(new WsModels.Welcome("welcome", 1, false, 5));
    assertEquals(5, live.points());

    live.onQueues(new WsModels.Queues("queues", false, 6, List.of()));
    assertEquals(6, live.points());
    assertTrue(told.isEmpty(), "earning a point is shown in settings, not chat");

    live.onQueues(new WsModels.Queues("queues", false, 4, List.of()));
    assertEquals(4, live.points());
    assertEquals("You used 2 points to get ahead. 4 left.", told.getLast().plain());

    live.onQueues(new WsModels.Queues("queues", false, List.of()));
    assertEquals(4, live.points(), "a server without points changes nothing");
  }
}

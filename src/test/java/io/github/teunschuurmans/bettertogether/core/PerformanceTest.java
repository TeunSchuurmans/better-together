package io.github.teunschuurmans.bettertogether.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels;
import io.github.teunschuurmans.bettertogether.core.api.FinderReports;
import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.api.WsModels;
import io.github.teunschuurmans.bettertogether.core.party.PartyChat;
import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.ScoreboardShaftParser;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker;
import io.github.teunschuurmans.bettertogether.core.shaft.TabListCorpseParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Performance budgets for the work the mod does while the game runs: reading the sidebar and tab
 * list (every 5 ticks), drawing the queue HUD (every frame), rebuilding it when the server's places
 * change, and checking every chat line for party messages. The budgets are 10 to 100 times what
 * these steps cost on a laptop, so a failure means a real slowdown (such as a regex gone wrong),
 * not a slow CI machine. Each test prints its average so trends show in the test output.
 */
class PerformanceTest {
  private static final int WARMUP = 5_000;
  private static final int RUNS = 20_000;

  /** Average nanoseconds per call of {@code step}, after a warm-up for the JIT. */
  private static double averageNanos(String name, Runnable step) {
    for (int i = 0; i < WARMUP; i++) {
      step.run();
    }
    long start = System.nanoTime();
    for (int i = 0; i < RUNS; i++) {
      step.run();
    }
    double average = (System.nanoTime() - start) / (double) RUNS;
    System.out.printf("[performance] %s: %.1f us per call%n", name, average / 1_000);
    return average;
  }

  private static void assertUnder(double averageNanos, long budgetMicros, String what) {
    assertTrue(
        averageNanos < budgetMicros * 1_000,
        what + " took " + averageNanos / 1_000 + " us on average, budget " + budgetMicros + " us");
  }

  private static String resource(String path) throws IOException {
    try (InputStream in = PerformanceTest.class.getResourceAsStream(path)) {
      if (in == null) {
        throw new IOException("Missing test resource " + path);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static List<String> lines(String path) throws IOException {
    return resource(path).lines().toList();
  }

  @Test
  void readingTheSidebarAndTabListInAShaftStaysCheap() throws IOException {
    List<String> sidebar = lines("/fixtures/scoreboard/onyx-1.txt");
    List<String> tabList = lines("/fixtures/tablist/jasper-1.txt");
    ShaftTracker tracker = new ShaftTracker();
    FinderReports finder = new FinderReports();

    // One read, as the shaft detector does it every 5 ticks (250 ms).
    double average =
        averageNanos(
            "shaft read",
            () -> {
              tracker.update(ScoreboardShaftParser.findCode(sidebar));
              List<Corpse> corpses = TabListCorpseParser.parse(tabList);
              finder.update(tracker.current(), ScoreboardShaftParser.findServer(sidebar), corpses);
            });

    assertTrue(tracker.current().isPresent(), "The fixture should be read as a shaft");
    assertUnder(average, 200, "A sidebar and tab list read");
  }

  @Test
  void readingTheSidebarOutsideAShaftStaysCheap() throws IOException {
    List<String> sidebar = lines("/fixtures/scoreboard/dwarven-mines.txt");
    ShaftTracker tracker = new ShaftTracker();

    double average =
        averageNanos(
            "sidebar read outside a shaft",
            () -> tracker.update(ScoreboardShaftParser.findCode(sidebar)));

    assertUnder(average, 50, "A sidebar read outside a shaft");
  }

  @Test
  void drawingAndRebuildingTheQueueHudStaysCheap() throws IOException {
    ApiModels.RegistrationList registrations =
        new Gson()
            .fromJson(resource("/contract/registrations.json"), ApiModels.RegistrationList.class);
    WsModels.Queues queues =
        new Gson().fromJson(resource("/contract/ws-queues.json"), WsModels.Queues.class);

    // When the server sends new places (every 2 s at most).
    double rebuild =
        averageNanos("queue HUD rebuild", () -> QueueHud.from(registrations, queues, true));
    // What the HUD element asks for every frame.
    List<QueueHud.Waiting> waiting = QueueHud.from(registrations, queues, true);
    double frame =
        averageNanos(
            "queue HUD frame",
            () -> {
              for (QueueHud.Waiting block : waiting) {
                block.title();
                block.lines();
              }
            });

    assertTrue(!waiting.isEmpty(), "The registrations should give HUD blocks");
    assertUnder(rebuild, 500, "Rebuilding the queue HUD");
    assertUnder(frame, 50, "The queue HUD's per-frame text");
  }

  @Test
  void checkingChatLinesForPartyMessagesStaysCheap() {
    List<String> messages =
        List.of(
            "[MVP+] Finder_1 invited [VIP] Waiter_1 to the party! They have 60 seconds to accept.",
            "[MVP+] Finder_1 has invited you to join their party!",
            "You have joined [MVP+] Finder_1's party!",
            "Guild > [MVP++] SomePlayer [Officer]: anyone have a spare Tungsten key?",
            "You uncovered a treasure chest!");

    // Every chat line goes through these checks, as the finder and as a waiter.
    double average =
        averageNanos(
            "party chat checks (5 lines)",
            () -> {
              for (String message : messages) {
                Optional<PartyChat.Invite> invite = PartyChat.invite(message);
                PartyChat.invitedBy(message);
                PartyChat.joinedPartyOf(message);
                invite.isPresent();
              }
            });

    assertTrue(PartyChat.invite(messages.get(0)).isPresent(), "The invite line should match");
    assertUnder(average, 100, "Checking 5 chat lines");
  }
}

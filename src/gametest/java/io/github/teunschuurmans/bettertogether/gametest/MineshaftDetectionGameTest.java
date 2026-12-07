package io.github.teunschuurmans.bettertogether.gametest;

import io.github.teunschuurmans.bettertogether.client.GameTestReaders;
import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.ScoreboardShaftParser;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftHud;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import io.github.teunschuurmans.bettertogether.core.shaft.TabListCorpseParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

/**
 * Scenarios S1 and S2 of the test bed: the mock Hypixel server shows mineshaft sidebars and corpse
 * tab lists, and the real client with the mod has to recognise them (US-01, US-02, US-03, US-24,
 * US-25).
 */
@SuppressWarnings("UnstableApiUsage")
public class MineshaftDetectionGameTest implements FabricClientGameTest {
  /** Enough ticks for the mod's four reads a second plus three missed reads before "left". */
  private static final int TIMEOUT_TICKS = 100;

  @Override
  public void runTest(ClientGameTestContext context) {
    Properties properties = new Properties();
    properties.setProperty("online-mode", "false");

    try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
        TestDedicatedServerConnection connection = server.connect();
        LogCapture log = LogCapture.attach()) {
      connection.waitForChunksRender();
      MockHypixel hypixel = new MockHypixel(server);

      ChatRecorder.clear();

      walkThroughShafts(context, hypixel, log);
      countCorpses(context, hypixel, log);

      // Safety rule: detecting shafts and corpses never makes the mod send chat or commands.
      context.waitTicks(20);
      if (!ChatRecorder.sent().isEmpty()) {
        throw new AssertionError("The mod sent chat or commands: " + ChatRecorder.sent());
      }
    }
  }

  /** S1: five shafts of every category, with the Dwarven Mines sidebar in between. */
  private static void walkThroughShafts(
      ClientGameTestContext context, MockHypixel hypixel, LogCapture log) {
    // The Onyx 1 sidebar exactly as captured on Hypixel.
    enterAndLeave(context, hypixel, log, Fixtures.lines("scoreboard/onyx-1.txt"), ShaftType.ONYX_1);
    // The others reuse the captured Dwarven Mines sidebar with the shaft code Hypixel appends.
    enterAndLeave(context, hypixel, log, sidebarWithCode("RUBY_C"), ShaftType.RUBY_CRYSTAL);
    enterAndLeave(context, hypixel, log, sidebarWithCode("FAIR_1"), ShaftType.VANGUARD);
    enterAndLeave(context, hypixel, log, sidebarWithCode("JASP_1"), ShaftType.JASPER);
    enterAndLeave(context, hypixel, log, sidebarWithCode("LITT_L"), ShaftType.LITTLEFOOTS_DEN);
  }

  private static void enterAndLeave(
      ClientGameTestContext context,
      MockHypixel hypixel,
      LogCapture log,
      List<String> shaftSidebar,
      ShaftType expected) {
    // Outside a shaft: nothing detected, no HUD.
    hypixel.showSidebar(Fixtures.lines("scoreboard/dwarven-mines.txt"));
    context.waitTicks(10);
    assertEquals(List.of(), hudLines(context), "HUD in the Dwarven Mines");

    log.clear();
    hypixel.showSidebar(shaftSidebar);
    String entered = "Entered " + expected.displayName() + " mineshaft";
    context.waitFor(client -> log.contains(entered), TIMEOUT_TICKS);
    assertEquals(
        List.of(expected.displayName() + " · " + expected.category().label()),
        hudLines(context),
        "HUD in " + expected.displayName());
    context.takeScreenshot("shaft-" + expected.name().toLowerCase(java.util.Locale.ROOT));

    log.clear();
    hypixel.showSidebar(Fixtures.lines("scoreboard/dwarven-mines.txt"));
    String left = "Left " + expected.displayName() + " mineshaft";
    context.waitFor(client -> log.contains(left), TIMEOUT_TICKS);
  }

  /** S2: corpse lines from the tab list, including repeated and looted corpses. */
  private static void countCorpses(
      ClientGameTestContext context, MockHypixel hypixel, LogCapture log) {
    log.clear();
    hypixel.showSidebar(sidebarWithCode("JASP_1"));
    hypixel.showTabList(Fixtures.lines("tablist/jasper-1.txt"));
    context.waitFor(client -> log.contains("Entered Jasper mineshaft"), TIMEOUT_TICKS);
    context.waitTicks(10);
    assertEquals(
        List.of("Jasper · gem/ore", "Corpses: Umber 1 · Tungsten 1"),
        hudLines(context),
        "HUD with the captured Jasper tab list");

    hypixel.showTabList(
        List.of(
            "Area: Mineshaft",
            "",
            "Frozen Corpses:",
            " Lapis: NOT LOOTED",
            " Lapis: NOT LOOTED",
            " Tungsten: LOOTED",
            " Vanguard: NOT LOOTED"));
    context.waitTicks(10);
    List<String> corpseLines = hudLines(context);
    context.takeScreenshot("shaft-jasper-corpses");
    if (corpseLines.size() != 2 || !corpseLines.get(1).contains("Lapis 2")) {
      throw new AssertionError("Expected two Lapis corpses on the HUD, got " + corpseLines);
    }

    hypixel.clearTabList();
    log.clear();
    hypixel.showSidebar(Fixtures.lines("scoreboard/dwarven-mines.txt"));
    context.waitFor(client -> log.contains("Left Jasper mineshaft"), TIMEOUT_TICKS);
  }

  /** What the HUD shows, computed from the sidebar and tab list exactly as the mod reads them. */
  private static List<String> hudLines(ClientGameTestContext context) {
    return context.computeOnClient(
        client -> {
          Optional<ShaftType> shaft =
              ScoreboardShaftParser.findCode(GameTestReaders.sidebar(client))
                  .flatMap(ShaftType::fromCode);
          List<Corpse> corpses =
              shaft.isPresent()
                  ? TabListCorpseParser.parse(GameTestReaders.tabList(client))
                  : List.of();
          return ShaftHud.lines(shaft, corpses);
        });
  }

  /** The captured Dwarven Mines sidebar with a shaft code on its date line, as inside a shaft. */
  private static List<String> sidebarWithCode(String code) {
    List<String> lines = new ArrayList<>(Fixtures.lines("scoreboard/dwarven-mines.txt"));
    lines.set(1, lines.get(1) + " " + code);
    return lines;
  }

  private static void assertEquals(Object expected, Object actual, String what) {
    if (!expected.equals(actual)) {
      throw new AssertionError(what + ": expected " + expected + " but was " + actual);
    }
  }
}

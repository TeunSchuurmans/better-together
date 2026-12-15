package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScoreboardShaftParserTest {

  private static List<String> fixture(String name) throws IOException {
    try (InputStream in =
        ScoreboardShaftParserTest.class.getResourceAsStream("/fixtures/scoreboard/" + name)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
    }
  }

  @Test
  void readsCodeFromOnyxShaftSample() throws IOException {
    Optional<String> code = ScoreboardShaftParser.findCode(fixture("onyx-1.txt"));
    assertEquals(Optional.of("ONYX_1"), code);
    assertEquals(Optional.of(ShaftType.ONYX_1), ShaftType.fromCode(code.orElseThrow()));
  }

  @Test
  void readsCodeFromPeridotShaftSampleAsTheModSeesIt() throws IOException {
    // Captured with /bettertogether dump: the raw sidebar has a two-digit year.
    Optional<String> code = ScoreboardShaftParser.findCode(fixture("peridot-1.txt"));
    assertEquals(Optional.of("PERI_1"), code);
    assertEquals(Optional.of(ShaftType.PERIDOT_1), ShaftType.fromCode(code.orElseThrow()));
  }

  @Test
  void readsCodeAndServerWhenHypixelSplitsTheServerIdWithAnUnknownCode() throws IOException {
    // Captured with /bt dump on 2026-12-15: "§u" sits inside the server id. Before this was
    // handled, the mod found the shaft but never reported it.
    List<String> sidebar = fixture("aquamarine-2.txt");
    assertEquals(Optional.of("AQUA_2"), ScoreboardShaftParser.findCode(sidebar));
    assertEquals(Optional.of("m102DE"), ScoreboardShaftParser.findServer(sidebar));
  }

  @Test
  void ignoresUnknownCodesInsideTheShaftCode() {
    List<String> sidebar = List.of("12/15/26 m102DE AQ§uUA_2§z");
    assertEquals(Optional.of("AQUA_2"), ScoreboardShaftParser.findCode(sidebar));
    assertEquals(Optional.of("m102DE"), ScoreboardShaftParser.findServer(sidebar));
  }

  @Test
  void ignoresFormattingCodes() {
    assertEquals(
        Optional.of("JASP_C"),
        ScoreboardShaftParser.findCode(List.of("§7 12/06/2026 §8m119AB §8JASP_C ")));
  }

  @Test
  void findsNothingInDwarvenMinesSample() throws IOException {
    assertTrue(ScoreboardShaftParser.findCode(fixture("dwarven-mines.txt")).isEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"12/06/2026 m119AB", "12/06/26 m119AB", "Purse: 15,904,664", ""})
  void findsNothingOutsideShaft(String line) {
    assertTrue(ScoreboardShaftParser.findCode(List.of("SKYBLOCK", line)).isEmpty());
  }

  @Test
  void keepsUnknownCodesForTheCaller() {
    assertEquals(
        Optional.of("NEWX_1"), ScoreboardShaftParser.findCode(List.of("12/06/2026 m1A NEWX_1")));
  }

  @Test
  void readsTheServerIdFromTheShaftLine() throws IOException {
    assertEquals(
        Optional.of("m119AB"),
        ScoreboardShaftParser.findServer(List.of("§7 12/06/2026 §8m119AB §8JASP_C ")));
    assertEquals(Optional.of("m237G"), ScoreboardShaftParser.findServer(fixture("peridot-1.txt")));
  }

  @Test
  void hasNoServerOutsideAShaftOrForAnOddId() {
    assertEquals(Optional.empty(), ScoreboardShaftParser.findServer(List.of("12/06/2026 m119AB")));
    assertEquals(
        Optional.empty(), ScoreboardShaftParser.findServer(List.of("12/06/2026 m1-19AB ONYX_1")));
  }
}

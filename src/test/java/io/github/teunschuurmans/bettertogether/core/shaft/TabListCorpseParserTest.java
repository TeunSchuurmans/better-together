package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** US-25: corpses come from the tab list's Frozen Corpses section. */
class TabListCorpseParserTest {

  private static List<String> fixture(String name) throws IOException {
    try (InputStream in =
        TabListCorpseParserTest.class.getResourceAsStream("/fixtures/tablist/" + name)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
    }
  }

  @Test
  void readsCorpsesFromJasperSample() throws IOException {
    assertEquals(
        List.of(new Corpse(CorpseType.UMBER, false), new Corpse(CorpseType.TUNGSTEN, false)),
        TabListCorpseParser.parse(fixture("jasper-1.txt")));
  }

  @Test
  void stopsAtNextSectionAndIgnoresFormatting() {
    List<String> tab =
        List.of(
            "§b§lFrozen Corpses:",
            " §6Lapis§f: §c§lNOT LOOTED",
            " §9Lapis§f: §a§lLOOTED",
            " §7Vanguard§f: §c§lNOT LOOTED",
            "§6§lBestiary:",
            " Lapis: NOT LOOTED");
    assertEquals(
        List.of(
            new Corpse(CorpseType.LAPIS, false),
            new Corpse(CorpseType.LAPIS, true),
            new Corpse(CorpseType.VANGUARD, false)),
        TabListCorpseParser.parse(tab));
  }

  @Test
  void acceptsGroupedCount() {
    assertEquals(
        List.of(new Corpse(CorpseType.LAPIS, false), new Corpse(CorpseType.LAPIS, false)),
        TabListCorpseParser.parse(List.of("Frozen Corpses:", " Lapis x2: NOT LOOTED")));
  }

  @Test
  void emptyWithoutSection() throws IOException {
    assertTrue(TabListCorpseParser.parse(List.of("Area: Dwarven Mines", " Lapis: x")).isEmpty());
  }

  @Test
  void summaryCountsPerTypeAndLooted() {
    List<Corpse> corpses =
        List.of(
            new Corpse(CorpseType.TUNGSTEN, false),
            new Corpse(CorpseType.LAPIS, true),
            new Corpse(CorpseType.LAPIS, false));
    assertEquals("Lapis 2 · Tungsten 1 (1 looted)", TabListCorpseParser.summary(corpses));
    assertEquals(
        "Umber 1", TabListCorpseParser.summary(List.of(new Corpse(CorpseType.UMBER, false))));
    assertEquals("", TabListCorpseParser.summary(List.of()));
  }

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({"Lapis, LAPIS", "umber, UMBER", "TUNGSTEN, TUNGSTEN", "Vanguard, VANGUARD"})
  void findsCorpseTypeByName(String name, CorpseType expected) {
    assertEquals(Optional.of(expected), CorpseType.fromName(name));
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> TabListCorpseParser.parse(null));
    assertThrows(NullPointerException.class, () -> new Corpse(null, false));
  }
}

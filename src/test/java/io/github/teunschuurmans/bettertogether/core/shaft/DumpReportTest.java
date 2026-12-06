package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.DumpReport.Helmet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** US-04: the dump shows the sidebar, the parsed type and nearby corpse helmets. */
class DumpReportTest {

  @Test
  void reportsShaftSidebarAndHelmets() {
    CorpseCounter corpses = new CorpseCounter();
    corpses.record(UUID.randomUUID(), CorpseType.LAPIS);
    List<String> lines =
        DumpReport.lines(
            List.of("§eSKYBLOCK", "§712/06/2026 §8m119AB ONYX_1"),
            Optional.of(ShaftType.ONYX_1),
            corpses,
            5,
            List.of(
                new Helmet(Optional.of("LAPIS_ARMOR_HELMET"), 12.4),
                new Helmet(Optional.empty(), 3)));
    assertEquals(
        List.of(
            "Better Together dump",
            "Sidebar (2 lines):",
            "  SKYBLOCK",
            "  12/06/2026 m119AB ONYX_1",
            "Shaft code: ONYX_1",
            "Parsed type: Onyx 1 (gem/ore)",
            "Tracked shaft: Onyx 1",
            "Corpses counted: Lapis 1",
            "Armour stands loaded: 5",
            "Armour stand helmets nearby (2):",
            "  LAPIS_ARMOR_HELMET -> Lapis, 12 blocks",
            "  no SkyBlock id -> -, 3 blocks"),
        lines);
  }

  @Test
  void reportsUnknownCodeAndEmptyState() {
    List<String> lines =
        DumpReport.lines(
            List.of("12/06/2026 m1A NEWX_1"), Optional.empty(), new CorpseCounter(), 0, List.of());
    assertTrue(lines.contains("Shaft code: NEWX_1"));
    assertTrue(lines.contains("Parsed type: unknown code"));
    assertTrue(lines.contains("Tracked shaft: none"));
    assertTrue(lines.contains("Corpses counted: none"));
  }
}

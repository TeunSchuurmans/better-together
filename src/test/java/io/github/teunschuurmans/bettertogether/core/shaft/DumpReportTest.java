package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** US-04: the dump shows the sidebar, the parsed type and the corpses. */
class DumpReportTest {

  @Test
  void reportsShaftSidebarAndCorpses() {
    List<String> lines =
        DumpReport.lines(
            List.of("§eSKYBLOCK", "§712/06/2026 §8m119AB ONYX_1"),
            Optional.of(ShaftType.ONYX_1),
            List.of("Frozen Corpses:", " Lapis: NOT LOOTED"));
    assertEquals(
        List.of(
            "Better Together dump",
            "Sidebar (2 lines):",
            "  SKYBLOCK",
            "  12/06/2026 m119AB ONYX_1",
            "Shaft code: ONYX_1",
            "Parsed type: Onyx 1 (gem/ore)",
            "Tracked shaft: Onyx 1",
            "Tab list: 2 lines",
            "Corpses (tab list): Lapis 1"),
        lines);
  }

  @Test
  void reportsUnknownCodeAndEmptyState() {
    List<String> lines =
        DumpReport.lines(List.of("12/06/2026 m1A NEWX_1"), Optional.empty(), List.of());
    assertTrue(lines.contains("Shaft code: NEWX_1"));
    assertTrue(lines.contains("Parsed type: unknown code"));
    assertTrue(lines.contains("Tracked shaft: none"));
    assertTrue(lines.contains("Corpses (tab list): none"));
  }
}

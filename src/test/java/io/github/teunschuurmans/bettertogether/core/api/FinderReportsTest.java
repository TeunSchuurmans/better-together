package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The finder's mod reports a shaft on entering, when corpses go up, and on leaving. */
class FinderReportsTest {
  private final FinderReports reports = new FinderReports();
  private static final Optional<ShaftType> ONYX = Optional.of(ShaftType.ONYX_1);
  private static final Optional<String> SERVER = Optional.of("m119AB");

  private static List<Corpse> corpses(CorpseType... types) {
    return java.util.Arrays.stream(types).map(type -> new Corpse(type, false)).toList();
  }

  @Test
  void reportsTheShaftOnEntering() {
    assertEquals(
        List.of(new WsModels.Sighting(ShaftType.ONYX_1, "m119AB", Map.of(CorpseType.LAPIS, 2))),
        reports.update(ONYX, SERVER, corpses(CorpseType.LAPIS, CorpseType.LAPIS)));
    assertEquals(List.of(), reports.update(ONYX, SERVER, corpses(CorpseType.LAPIS)));
  }

  @Test
  void reportsAgainOnlyWhenACountGoesUp() {
    reports.update(ONYX, SERVER, corpses());
    List<Object> more = reports.update(ONYX, SERVER, corpses(CorpseType.UMBER));
    assertEquals(
        List.of(new WsModels.Sighting(ShaftType.ONYX_1, "m119AB", Map.of(CorpseType.UMBER, 1))),
        more);
    assertEquals(List.of(), reports.update(ONYX, SERVER, corpses(CorpseType.UMBER)));
  }

  @Test
  void reportsLeavingOnce() {
    reports.update(ONYX, SERVER, corpses());
    assertEquals(
        List.of(new WsModels.LeftShaft()), reports.update(Optional.empty(), SERVER, corpses()));
    assertEquals(List.of(), reports.update(Optional.empty(), Optional.empty(), corpses()));
    assertNull(reports.current());
  }

  @Test
  void waitsForTheServerIdBeforeReporting() {
    assertEquals(List.of(), reports.update(ONYX, Optional.empty(), corpses()));
    reports.update(ONYX, SERVER, corpses());
    assertEquals(List.of(), reports.update(ONYX, Optional.empty(), corpses()), "a missed read");
  }

  @Test
  void aNewShaftLeavesTheOldOneFirst() {
    reports.update(ONYX, SERVER, corpses());
    List<Object> messages = reports.update(Optional.of(ShaftType.VANGUARD), SERVER, corpses());
    assertEquals(new WsModels.LeftShaft(), messages.get(0));
    assertTrue(
        messages.get(1) instanceof WsModels.Sighting s && s.shaftType() == ShaftType.VANGUARD);
  }

  @Test
  void resendsTheCurrentShaftAfterAReconnect() {
    reports.update(ONYX, SERVER, corpses(CorpseType.TUNGSTEN));
    assertEquals(
        new WsModels.Sighting(ShaftType.ONYX_1, "m119AB", Map.of(CorpseType.TUNGSTEN, 1)),
        reports.current());
  }
}

package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker.Change;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** US-01 (unknown codes) and US-02 (entering and leaving). */
class ShaftTrackerTest {
  private static final Optional<String> NONE = Optional.empty();

  private final ShaftTracker tracker = new ShaftTracker();

  private static Optional<String> code(String code) {
    return Optional.of(code);
  }

  @Test
  void staysQuietOutsideShaft() {
    assertEquals(List.of(), tracker.update(NONE));
    assertTrue(tracker.current().isEmpty());
  }

  @Test
  void reportsEnterOnce() {
    assertEquals(List.of(new Change.Entered(ShaftType.ONYX_1)), tracker.update(code("ONYX_1")));
    assertEquals(List.of(), tracker.update(code("ONYX_1")));
    assertEquals(Optional.of(ShaftType.ONYX_1), tracker.current());
  }

  @Test
  void singleMissFiresNothing() {
    tracker.update(code("ONYX_1"));
    assertEquals(List.of(), tracker.update(NONE));
    assertEquals(List.of(), tracker.update(code("ONYX_1")));
    assertEquals(List.of(), tracker.update(NONE));
    assertEquals(List.of(), tracker.update(NONE));
    assertEquals(Optional.of(ShaftType.ONYX_1), tracker.current());
  }

  @Test
  void reportsLeaveAfterThreeMissesInARow() {
    tracker.update(code("ONYX_1"));
    tracker.update(NONE);
    tracker.update(NONE);
    assertEquals(List.of(new Change.Left(ShaftType.ONYX_1)), tracker.update(NONE));
    assertTrue(tracker.current().isEmpty());
    assertEquals(List.of(), tracker.update(NONE));
  }

  @Test
  void codeChangeFiresLeftThenEntered() {
    tracker.update(code("ONYX_1"));
    assertEquals(
        List.of(new Change.Left(ShaftType.ONYX_1), new Change.Entered(ShaftType.JASPER_CRYSTAL)),
        tracker.update(code("JASP_C")));
  }

  @Test
  void unknownCodeIsReportedOnceAndNeverEntered() {
    assertEquals(List.of(new Change.UnknownCode("NEWX_1")), tracker.update(code("NEWX_1")));
    assertEquals(List.of(), tracker.update(code("NEWX_1")));
    assertTrue(tracker.current().isEmpty());
  }

  @Test
  void unknownCodeCountsAsMissWhileInShaft() {
    tracker.update(code("ONYX_1"));
    tracker.update(NONE);
    tracker.update(NONE);
    assertEquals(
        List.of(new Change.Left(ShaftType.ONYX_1), new Change.UnknownCode("NEWX_1")),
        tracker.update(code("NEWX_1")));
  }

  @Test
  void customMissCount() {
    ShaftTracker quick = new ShaftTracker(1);
    quick.update(code("FAIR_1"));
    assertEquals(List.of(new Change.Left(ShaftType.VANGUARD)), quick.update(NONE));
  }

  @Test
  void rejectsInvalidInput() {
    assertThrows(IllegalArgumentException.class, () -> new ShaftTracker(0));
    assertThrows(NullPointerException.class, () -> tracker.update(null));
  }
}

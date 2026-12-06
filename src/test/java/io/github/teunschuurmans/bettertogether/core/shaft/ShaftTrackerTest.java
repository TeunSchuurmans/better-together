package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker.Change;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ShaftTrackerTest {
  private static final Optional<String> NONE = Optional.empty();

  private final ShaftTracker tracker = new ShaftTracker(3);

  @Test
  void staysQuietOutsideShaft() {
    assertTrue(tracker.update(NONE).isEmpty());
    assertTrue(tracker.currentCode().isEmpty());
  }

  @Test
  void reportsEnterOnceForKnownCode() {
    assertEquals(
        Optional.of(new Change.Entered("ONYX_1", Optional.of(ShaftType.ONYX_1))),
        tracker.update(Optional.of("ONYX_1")));
    assertTrue(tracker.update(Optional.of("ONYX_1")).isEmpty());
    assertEquals(Optional.of("ONYX_1"), tracker.currentCode());
  }

  @Test
  void reportsEnterWithEmptyTypeForUnknownCode() {
    assertEquals(
        Optional.of(new Change.Entered("NEWX_1", Optional.empty())),
        tracker.update(Optional.of("NEWX_1")));
  }

  @Test
  void ignoresShortGapsInTheCode() {
    tracker.update(Optional.of("ONYX_1"));
    assertTrue(tracker.update(NONE).isEmpty());
    assertTrue(tracker.update(NONE).isEmpty());
    assertTrue(tracker.update(Optional.of("ONYX_1")).isEmpty());
    assertTrue(tracker.update(NONE).isEmpty());
    assertTrue(tracker.update(NONE).isEmpty());
    assertEquals(Optional.of("ONYX_1"), tracker.currentCode());
  }

  @Test
  void reportsLeaveAfterEnoughMisses() {
    tracker.update(Optional.of("ONYX_1"));
    tracker.update(NONE);
    tracker.update(NONE);
    assertEquals(Optional.of(new Change.Left("ONYX_1")), tracker.update(NONE));
    assertTrue(tracker.currentCode().isEmpty());
    assertTrue(tracker.update(NONE).isEmpty());
  }

  @Test
  void reportsNewEnterWhenCodeChanges() {
    tracker.update(Optional.of("ONYX_1"));
    assertEquals(
        Optional.of(new Change.Entered("JASP_C", Optional.of(ShaftType.JASPER_CRYSTAL))),
        tracker.update(Optional.of("JASP_C")));
  }

  @Test
  void rejectsInvalidSettings() {
    assertThrows(IllegalArgumentException.class, () -> new ShaftTracker(0));
    assertThrows(NullPointerException.class, () -> tracker.update(null));
  }
}

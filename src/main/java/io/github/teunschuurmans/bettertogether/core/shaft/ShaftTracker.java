package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Objects;
import java.util.Optional;

/**
 * Turns a stream of scoreboard readings into "entered shaft" and "left shaft" events.
 *
 * <p>Hypixel shows no chat message when a shaft is entered or left, so the shaft code on the
 * scoreboard is the only signal. The player is in a shaft while the code is shown and has left it
 * once the code has been missing for {@code missesBeforeLeave} readings in a row, so a scoreboard
 * that briefly redraws during a world change does not count as leaving.
 */
public final class ShaftTracker {
  /** What changed after a reading. */
  public sealed interface Change {
    /** The player entered a shaft. {@code type} is empty when Hypixel used an unknown code. */
    record Entered(String code, Optional<ShaftType> type) implements Change {}

    /** The player left the shaft they were in. */
    record Left(String code) implements Change {}
  }

  private final int missesBeforeLeave;
  private String currentCode;
  private int misses;

  /** Creates a tracker that reports leaving after {@code missesBeforeLeave} empty readings. */
  public ShaftTracker(int missesBeforeLeave) {
    if (missesBeforeLeave < 1) {
      throw new IllegalArgumentException("missesBeforeLeave must be at least 1");
    }
    this.missesBeforeLeave = missesBeforeLeave;
  }

  /** The code of the shaft the player is in, or empty when not in a shaft. */
  public Optional<String> currentCode() {
    return Optional.ofNullable(currentCode);
  }

  /**
   * Feeds one reading: the code found on the scoreboard, or empty when none was shown. Returns the
   * change it caused, if any. A different code replaces the old one as a leave followed by an
   * enter; only the enter is returned, and the caller sees the new code.
   */
  public Optional<Change> update(Optional<String> code) {
    Objects.requireNonNull(code, "code");
    if (code.isPresent()) {
      misses = 0;
      String seen = code.get();
      if (seen.equals(currentCode)) {
        return Optional.empty();
      }
      currentCode = seen;
      return Optional.of(new Change.Entered(seen, ShaftType.fromCode(seen)));
    }
    if (currentCode == null) {
      return Optional.empty();
    }
    misses++;
    if (misses < missesBeforeLeave) {
      return Optional.empty();
    }
    String left = currentCode;
    currentCode = null;
    misses = 0;
    return Optional.of(new Change.Left(left));
  }
}

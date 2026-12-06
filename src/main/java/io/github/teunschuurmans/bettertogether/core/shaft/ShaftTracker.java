package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Turns a stream of scoreboard readings into "entered shaft" and "left shaft" events.
 *
 * <p>Hypixel shows no chat message when a shaft is entered or left, so the shaft code on the
 * scoreboard is the only signal. The player is in a shaft while a known code is shown and has left
 * it once the code has been missing for {@code missesBeforeLeave} readings in a row, so a
 * scoreboard that briefly redraws does not count as leaving. An unknown code counts as "not in a
 * shaft" and is reported once, so it can be logged without ever showing a wrong type.
 */
public final class ShaftTracker {
  /** Readings without a code before the player counts as having left (open question Q6). */
  public static final int DEFAULT_MISSES_BEFORE_LEAVE = 3;

  /** Something that changed after a reading. */
  public sealed interface Change {
    /** The player entered a shaft of this type. */
    record Entered(ShaftType type) implements Change {}

    /** The player left the shaft of this type. */
    record Left(ShaftType type) implements Change {}

    /** Hypixel showed a code this version of the mod does not know. Reported once per code. */
    record UnknownCode(String code) implements Change {}
  }

  private final int missesBeforeLeave;
  private final Set<String> reportedUnknownCodes = new HashSet<>();
  private ShaftType current;
  private int misses;

  /** Creates a tracker that counts as leaving after {@link #DEFAULT_MISSES_BEFORE_LEAVE} misses. */
  public ShaftTracker() {
    this(DEFAULT_MISSES_BEFORE_LEAVE);
  }

  /** Creates a tracker that counts as leaving after {@code missesBeforeLeave} empty readings. */
  public ShaftTracker(int missesBeforeLeave) {
    if (missesBeforeLeave < 1) {
      throw new IllegalArgumentException("missesBeforeLeave must be at least 1");
    }
    this.missesBeforeLeave = missesBeforeLeave;
  }

  /** The shaft the player is in, or empty when not in a known shaft. */
  public Optional<ShaftType> current() {
    return Optional.ofNullable(current);
  }

  /**
   * Feeds one reading: the raw code found on the scoreboard, or empty when none was shown. Returns
   * what changed, in order; usually nothing. When the code switches to another known type, the
   * result is a {@code Left} for the old type followed by an {@code Entered} for the new one.
   */
  public List<Change> update(Optional<String> code) {
    Objects.requireNonNull(code, "code");
    Optional<ShaftType> type = code.flatMap(ShaftType::fromCode);
    if (type.isPresent()) {
      return seen(type.get());
    }
    // No code, or one this version does not know: both count as "not in a shaft".
    List<Change> changes = new ArrayList<>(missed());
    if (code.isPresent() && reportedUnknownCodes.add(code.get())) {
      changes.add(new Change.UnknownCode(code.get()));
    }
    return List.copyOf(changes);
  }

  private List<Change> seen(ShaftType type) {
    misses = 0;
    if (type == current) {
      return List.of();
    }
    ShaftType previous = current;
    current = type;
    return previous == null
        ? List.of(new Change.Entered(type))
        : List.of(new Change.Left(previous), new Change.Entered(type));
  }

  private List<Change> missed() {
    if (current == null) {
      return List.of();
    }
    misses++;
    if (misses < missesBeforeLeave) {
      return List.of();
    }
    ShaftType left = current;
    current = null;
    misses = 0;
    return List.of(new Change.Left(left));
  }
}

package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.UUID;

/**
 * Counts the frozen corpses seen in the current shaft, once each.
 *
 * <p>Corpses are keyed by their entity UUID, so a corpse that goes out of view and comes back is
 * not counted twice. Call {@link #reset()} when the player leaves the shaft.
 */
public final class CorpseCounter {
  private final Map<UUID, CorpseType> seen = new HashMap<>();

  /** Records a corpse. Returns {@code true} when it had not been counted before. */
  public boolean record(UUID entityId, CorpseType type) {
    Objects.requireNonNull(entityId, "entityId");
    Objects.requireNonNull(type, "type");
    return seen.putIfAbsent(entityId, type) == null;
  }

  /** The number of corpses seen per type, with every type present (zero when none were seen). */
  public Map<CorpseType, Integer> counts() {
    Map<CorpseType, Integer> counts = new EnumMap<>(CorpseType.class);
    for (CorpseType type : CorpseType.values()) {
      counts.put(type, 0);
    }
    for (CorpseType type : seen.values()) {
      counts.merge(type, 1, Integer::sum);
    }
    return Collections.unmodifiableMap(counts);
  }

  /** The total number of corpses seen. */
  public int total() {
    return seen.size();
  }

  /** Forgets every corpse, for example when the player leaves the shaft. */
  public void reset() {
    seen.clear();
  }

  /**
   * The counts as shown in the HUD, skipping types with none, for example {@code Lapis 2 · Tungsten
   * 1}. Empty when no corpse has been seen.
   */
  public String summary() {
    StringJoiner joiner = new StringJoiner(" · ");
    counts()
        .forEach(
            (type, count) -> {
              if (count > 0) {
                joiner.add(type.displayName() + " " + count);
              }
            });
    return joiner.toString();
  }
}

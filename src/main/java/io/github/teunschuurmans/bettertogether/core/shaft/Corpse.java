package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Objects;

/** One frozen corpse in the current shaft, as listed in the tab list. */
public record Corpse(CorpseType type, boolean looted) {
  public Corpse {
    Objects.requireNonNull(type, "type");
  }
}

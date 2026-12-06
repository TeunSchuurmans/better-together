package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Builds the HUD text for the current shaft, so the wording is tested without the game. */
public final class ShaftHud {
  private ShaftHud() {}

  /**
   * The HUD lines: nothing outside a shaft; otherwise the type and category, for example {@code
   * Onyx 1 · gem/ore}, followed by the corpse counts when the shaft has corpses.
   */
  public static List<String> lines(Optional<ShaftType> shaft, List<Corpse> corpses) {
    Objects.requireNonNull(shaft, "shaft");
    Objects.requireNonNull(corpses, "corpses");
    if (shaft.isEmpty()) {
      return List.of();
    }
    ShaftType type = shaft.get();
    List<String> lines = new ArrayList<>();
    lines.add(type.displayName() + " · " + type.category().label());
    String summary = TabListCorpseParser.summary(corpses);
    if (!summary.isEmpty()) {
      lines.add("Corpses: " + summary);
    }
    return List.copyOf(lines);
  }
}

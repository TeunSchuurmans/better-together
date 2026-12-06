package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** The frozen corpse types found in Glacite mineshafts. */
public enum CorpseType {
  LAPIS("Lapis"),
  UMBER("Umber"),
  TUNGSTEN("Tungsten"),
  VANGUARD("Vanguard");

  private final String displayName;

  CorpseType(String displayName) {
    this.displayName = displayName;
  }

  /** The name shown to the player and in the tab list, for example {@code Lapis}. */
  public String displayName() {
    return displayName;
  }

  /** Finds the corpse type by its tab list name, ignoring case. */
  public static Optional<CorpseType> fromName(String name) {
    Objects.requireNonNull(name, "name");
    String wanted = name.strip().toLowerCase(Locale.ROOT);
    for (CorpseType type : values()) {
      if (type.displayName.toLowerCase(Locale.ROOT).equals(wanted)) {
        return Optional.of(type);
      }
    }
    return Optional.empty();
  }
}

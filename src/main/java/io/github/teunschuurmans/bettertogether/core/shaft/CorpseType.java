package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Objects;
import java.util.Optional;

/**
 * The frozen corpse types found in Glacite mineshafts.
 *
 * <p>A corpse is an armour stand wearing the helmet of its armour set. The helmet's SkyBlock item
 * id tells the types apart. These ids come from community research and still need confirming with
 * in-game samples.
 */
public enum CorpseType {
  LAPIS("Lapis", "LAPIS_ARMOR_HELMET"),
  UMBER("Umber", "ARMOR_OF_YOG_HELMET"),
  TUNGSTEN("Tungsten", "MINERAL_HELMET"),
  VANGUARD("Vanguard", "VANGUARD_HELMET");

  private final String displayName;
  private final String helmetId;

  CorpseType(String displayName, String helmetId) {
    this.displayName = displayName;
    this.helmetId = helmetId;
  }

  /** The name shown to the player, for example {@code Lapis}. */
  public String displayName() {
    return displayName;
  }

  /** The SkyBlock item id of the helmet this corpse wears. */
  public String helmetId() {
    return helmetId;
  }

  /** Finds the corpse type for a helmet's SkyBlock item id, or empty for any other item. */
  public static Optional<CorpseType> fromHelmetId(String helmetId) {
    Objects.requireNonNull(helmetId, "helmetId");
    for (CorpseType type : values()) {
      if (type.helmetId.equals(helmetId)) {
        return Optional.of(type);
      }
    }
    return Optional.empty();
  }
}

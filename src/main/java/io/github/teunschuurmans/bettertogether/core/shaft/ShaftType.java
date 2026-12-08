package io.github.teunschuurmans.bettertogether.core.shaft;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The Glacite mineshaft variants Hypixel can generate.
 *
 * <p>Each variant has the short code Hypixel shows on the scoreboard while the player is inside a
 * shaft: a four-letter family prefix and a suffix ({@code 1}, {@code 2}, {@code C} for crystal,
 * {@code L} for Littlefoot's Den). The exact separator Hypixel uses is still to be confirmed with
 * real samples, so {@link #fromCode} accepts the code with or without an underscore.
 */
public enum ShaftType {
  TOPAZ_1("TOPA", "1", "Topaz", "Topaz 1"),
  TOPAZ_2("TOPA", "2", "Topaz", "Topaz 2"),
  SAPPHIRE_1("SAPP", "1", "Sapphire", "Sapphire 1"),
  SAPPHIRE_2("SAPP", "2", "Sapphire", "Sapphire 2"),
  AMETHYST_1("AMET", "1", "Amethyst", "Amethyst 1"),
  AMETHYST_2("AMET", "2", "Amethyst", "Amethyst 2"),
  AMBER_1("AMBE", "1", "Amber", "Amber 1"),
  AMBER_2("AMBE", "2", "Amber", "Amber 2"),
  JADE_1("JADE", "1", "Jade", "Jade 1"),
  JADE_2("JADE", "2", "Jade", "Jade 2"),
  TITANIUM("TITA", "1", "Titanium", "Titanium"),
  UMBER("UMBE", "1", "Umber", "Umber"),
  TUNGSTEN("TUNG", "1", "Tungsten", "Tungsten"),
  VANGUARD("FAIR", "1", "Vanguard", "Vanguard"),
  RUBY_1("RUBY", "1", "Ruby", "Ruby 1"),
  RUBY_2("RUBY", "2", "Ruby", "Ruby 2"),
  RUBY_CRYSTAL("RUBY", "C", "Ruby", "Ruby Crystal"),
  ONYX_1("ONYX", "1", "Onyx", "Onyx 1"),
  ONYX_2("ONYX", "2", "Onyx", "Onyx 2"),
  ONYX_CRYSTAL("ONYX", "C", "Onyx", "Onyx Crystal"),
  AQUAMARINE_1("AQUA", "1", "Aquamarine", "Aquamarine 1"),
  AQUAMARINE_2("AQUA", "2", "Aquamarine", "Aquamarine 2"),
  AQUAMARINE_CRYSTAL("AQUA", "C", "Aquamarine", "Aquamarine Crystal"),
  CITRINE_1("CITR", "1", "Citrine", "Citrine 1"),
  CITRINE_2("CITR", "2", "Citrine", "Citrine 2"),
  CITRINE_CRYSTAL("CITR", "C", "Citrine", "Citrine Crystal"),
  PERIDOT_1("PERI", "1", "Peridot", "Peridot 1"),
  PERIDOT_2("PERI", "2", "Peridot", "Peridot 2"),
  PERIDOT_CRYSTAL("PERI", "C", "Peridot", "Peridot Crystal"),
  JASPER("JASP", "1", "Jasper", "Jasper"),
  JASPER_CRYSTAL("JASP", "C", "Jasper", "Jasper Crystal"),
  OPAL("OPAL", "1", "Opal", "Opal"),
  OPAL_CRYSTAL("OPAL", "C", "Opal", "Opal Crystal"),
  LITTLEFOOTS_DEN("LITT", "L", "Littlefoot's Den", "Littlefoot's Den");

  private final String prefix;
  private final String suffix;
  private final String family;
  private final String displayName;
  private final ShaftCategory category;

  ShaftType(String prefix, String suffix, String family, String displayName) {
    this.prefix = prefix;
    this.suffix = suffix;
    this.family = family;
    this.displayName = displayName;
    // Littlefoot's Den has no agreed category yet (open question Q10); gem/ore is the default.
    if (prefix.equals("FAIR")) {
      this.category = ShaftCategory.VANGUARD;
    } else if (suffix.equals("C")) {
      this.category = ShaftCategory.CRYSTAL;
    } else {
      this.category = ShaftCategory.GEMSTONE_ORE;
    }
  }

  /** The code without separator, for example {@code JASPC}. */
  public String code() {
    return prefix + suffix;
  }

  /** The gem or ore family, for example {@code Jasper} for both Jasper and Jasper Crystal. */
  public String family() {
    return family;
  }

  /** The name shown to the player, for example {@code Jasper Crystal}. */
  public String displayName() {
    return displayName;
  }

  /**
   * The server's queue for this type: Vanguard and each crystal type have their own, gem/ore
   * variants share one per family ({@code ONYX_1} and {@code ONYX_2} are both {@code ONYX}).
   */
  public String queueKey() {
    return name().replaceFirst("_[12]$", "");
  }

  /** The category that decides the invite rules for this shaft. */
  public ShaftCategory category() {
    return category;
  }

  /**
   * Finds the variant for a scoreboard code such as {@code TOPA1} or {@code TOPA_1}, ignoring case
   * and surrounding whitespace.
   */
  public static Optional<ShaftType> fromCode(String code) {
    Objects.requireNonNull(code, "code");
    String normalized = code.strip().replace("_", "").toUpperCase(Locale.ROOT);
    for (ShaftType type : values()) {
      if (type.code().equals(normalized)) {
        return Optional.of(type);
      }
    }
    return Optional.empty();
  }
}

package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.Map;

/**
 * Text colours (RGB) for the screen: each gemstone in the colour Hypixel gives its crystal's name,
 * ores and corpses in the colour of their material.
 */
public final class ShaftColors {
  private static final int WHITE = 0xFFFFFF;

  private static final Map<String, Integer> COLORS =
      Map.ofEntries(
          // Hypixel's colour codes for the crystal names (NEU item repository).
          Map.entry("Topaz", 0xFFFF55), // §e
          Map.entry("Sapphire", 0x55FFFF), // §b
          Map.entry("Amethyst", 0xAA00AA), // §5
          Map.entry("Amber", 0xFFAA00), // §6
          Map.entry("Jade", 0x55FF55), // §a
          Map.entry("Ruby", 0xFF5555), // §c
          Map.entry("Onyx", 0x555555), // §8
          Map.entry("Aquamarine", 0x5555FF), // §9
          Map.entry("Citrine", 0xAA0000), // §4
          Map.entry("Peridot", 0x00AA00), // §2
          Map.entry("Jasper", 0xFF55FF), // §d
          Map.entry("Opal", 0xFFFFFF), // §f
          // Ores and the misc shafts.
          Map.entry("Titanium", 0xD8D8D8),
          Map.entry("Umber", 0xB87333),
          Map.entry("Tungsten", 0x9AA3AD),
          Map.entry("Vanguard", 0x55FFFF),
          // Littlefoot is Bigfoot's little brother: the tan of his fur.
          Map.entry("Littlefoot's Den", 0xD2A679));

  private ShaftColors() {}

  /** The colour of a row's name; crystal rows take their gemstone's colour. */
  public static int of(ShaftChoice choice) {
    String key = choice.isGemOre() ? choice.family() : choice.type().family();
    return COLORS.getOrDefault(key, WHITE);
  }

  /** The colour of a corpse type: Lapis blue, Umber brown, Tungsten grey, Vanguard aqua. */
  public static int of(CorpseType corpse) {
    return switch (corpse) {
      case LAPIS -> 0x5555FF;
      case UMBER -> COLORS.get("Umber");
      case TUNGSTEN -> COLORS.get("Tungsten");
      case VANGUARD -> COLORS.get("Vanguard");
    };
  }
}

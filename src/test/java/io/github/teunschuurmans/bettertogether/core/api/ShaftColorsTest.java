package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Every gemstone gets its own colour, and crystal rows share their gemstone's colour. */
class ShaftColorsTest {
  private static ShaftChoice row(String name) {
    return ShaftChoice.all().stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow();
  }

  @Test
  void crystalsMatchTheirGemstone() {
    assertEquals(0xFF5555, ShaftColors.of(row("Ruby")));
    assertEquals(ShaftColors.of(row("Ruby")), ShaftColors.of(row("Ruby Crystal")));
    assertEquals(ShaftColors.of(row("Opal")), ShaftColors.of(row("Opal Crystal")));
  }

  @Test
  void everyGemstoneHasItsOwnColour() {
    Set<Integer> seen = new HashSet<>();
    for (ShaftChoice choice : ShaftChoice.all()) {
      if (choice.section() == ShaftChoice.Section.GEMSTONE) {
        seen.add(ShaftColors.of(choice));
      }
    }
    assertEquals(12, seen.size());
  }

  @Test
  void corpsesHaveTheirMaterialColour() {
    assertEquals(0x5555FF, ShaftColors.of(CorpseType.LAPIS));
    assertEquals(ShaftColors.of(row("Umber")), ShaftColors.of(CorpseType.UMBER));
    assertNotEquals(ShaftColors.of(CorpseType.UMBER), ShaftColors.of(CorpseType.TUNGSTEN));
  }

  @Test
  void littlefootsDenIsNotGemstoneGreen() {
    assertNotEquals(ShaftColors.of(row("Jade")), ShaftColors.of(row("Littlefoot's Den")));
    assertNotEquals(ShaftColors.of(row("Peridot")), ShaftColors.of(row("Littlefoot's Den")));
  }
}

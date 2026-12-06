package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** US-24: every shaft type maps to one category from the Shaft categories table. */
class ShaftCategoryTest {

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({
    "VANGUARD, VANGUARD",
    "RUBY_CRYSTAL, CRYSTAL",
    "ONYX_CRYSTAL, CRYSTAL",
    "AQUAMARINE_CRYSTAL, CRYSTAL",
    "CITRINE_CRYSTAL, CRYSTAL",
    "PERIDOT_CRYSTAL, CRYSTAL",
    "JASPER_CRYSTAL, CRYSTAL",
    "OPAL_CRYSTAL, CRYSTAL",
    "ONYX_1, GEMSTONE_ORE",
    "TOPAZ_2, GEMSTONE_ORE",
    "JASPER, GEMSTONE_ORE",
    "OPAL, GEMSTONE_ORE",
    "TITANIUM, GEMSTONE_ORE",
    "UMBER, GEMSTONE_ORE",
    "TUNGSTEN, GEMSTONE_ORE",
    "LITTLEFOOTS_DEN, GEMSTONE_ORE",
  })
  void mapsTypeToCategory(ShaftType type, ShaftCategory expected) {
    assertEquals(expected, type.category());
  }

  @Test
  void countsPerCategory() {
    int vanguard = 0;
    int crystal = 0;
    int gemOre = 0;
    for (ShaftType type : ShaftType.values()) {
      switch (type.category()) {
        case VANGUARD -> vanguard++;
        case CRYSTAL -> crystal++;
        case GEMSTONE_ORE -> gemOre++;
      }
    }
    assertEquals(1, vanguard);
    assertEquals(7, crystal);
    assertEquals(26, gemOre);
  }

  @Test
  void inviteCapsFollowTheTable() {
    assertEquals(3, ShaftCategory.VANGUARD.maxInvites());
    assertEquals(3, ShaftCategory.CRYSTAL.maxInvites());
    assertEquals(1, ShaftCategory.GEMSTONE_ORE.maxInvites());
  }
}

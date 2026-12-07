package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice.Section;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The shaft list on the Better Together screen: four sections, every shaft exactly once. */
class ShaftChoiceTest {
  private static List<String> names(Section section) {
    return ShaftChoice.all().stream()
        .filter(c -> c.section() == section)
        .map(ShaftChoice::name)
        .toList();
  }

  @Test
  void groupsTheShaftsIntoFourSections() {
    assertEquals(
        List.of(
            "Ruby Crystal",
            "Onyx Crystal",
            "Aquamarine Crystal",
            "Citrine Crystal",
            "Peridot Crystal",
            "Jasper Crystal",
            "Opal Crystal"),
        names(Section.CRYSTAL));
    assertEquals(
        List.of(
            "Topaz",
            "Sapphire",
            "Amethyst",
            "Amber",
            "Jade",
            "Ruby",
            "Onyx",
            "Aquamarine",
            "Citrine",
            "Peridot",
            "Jasper",
            "Opal"),
        names(Section.GEMSTONE));
    assertEquals(List.of("Titanium", "Umber", "Tungsten"), names(Section.ORE));
    assertEquals(List.of("Vanguard", "Littlefoot's Den"), names(Section.MISC));
  }

  @Test
  void sectionsComeInScreenOrder() {
    List<Section> order = ShaftChoice.all().stream().map(ShaftChoice::section).distinct().toList();
    assertEquals(List.of(Section.values()), order);
  }

  @Test
  void tickingEveryRowWaitsForEveryShaftType() {
    RegistrationForm form = new RegistrationForm();
    for (ShaftChoice choice : ShaftChoice.all()) {
      assertFalse(choice.waiting(form));
      choice.setWaiting(form, true);
      assertTrue(choice.waiting(form), choice.name());
    }
    long types = form.toList().registrations().stream().mapToLong(r -> r.shaftTypes().size()).sum();
    assertEquals(ShaftType.values().length, types);

    for (ShaftChoice choice : ShaftChoice.all()) {
      choice.setWaiting(form, false);
    }
    assertEquals(0, form.queueCount());
  }

  @Test
  void onlyGemstoneAndOreRowsTakeMinimums() {
    for (ShaftChoice choice : ShaftChoice.all()) {
      boolean expected = choice.section() == Section.GEMSTONE || choice.section() == Section.ORE;
      assertEquals(expected, choice.takesMinimums(), choice.name());
    }
  }
}

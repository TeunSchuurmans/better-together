package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** US-07 and US-08: the screen's model turns into lists the server accepts. */
class RegistrationFormTest {
  private static final Gson GSON = new Gson();

  @Test
  void anEmptyFormSendsAnEmptyList() {
    RegistrationForm form = new RegistrationForm();
    assertEquals("{\"registrations\":[]}", GSON.toJson(form.toList()));
    assertEquals(0, form.queueCount());
  }

  @Test
  void buildsOneRequestPerCategoryAndOnePerGemOreFamily() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setCrystal(ShaftType.RUBY_CRYSTAL, true);
    form.setCrystal(ShaftType.ONYX_CRYSTAL, true);
    form.setWaiting("Onyx", true);
    form.setMinimum("Onyx", CorpseType.LAPIS, 2);
    form.setMinimum("Onyx", CorpseType.UMBER, 0);
    form.setWaiting("Ruby", true);
    form.setWaiting("Titanium", true);

    assertEquals(
        JsonParser.parseString(
            "{\"registrations\":["
                + "{\"category\":\"VANGUARD\",\"shaftTypes\":[\"VANGUARD\"]},"
                + "{\"category\":\"CRYSTAL\",\"shaftTypes\":[\"RUBY_CRYSTAL\",\"ONYX_CRYSTAL\"]},"
                + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"ONYX_1\",\"ONYX_2\"],"
                + "\"minCorpses\":{\"LAPIS\":2}},"
                + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"RUBY_1\",\"RUBY_2\"]},"
                + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"TITANIUM\"]}]}"),
        JsonParser.parseString(GSON.toJson(form.toList())));
    assertEquals(6, form.queueCount());
  }

  @Test
  void neverSendsTheSameTypeTwice() {
    RegistrationForm form = new RegistrationForm();
    for (String family : RegistrationForm.gemOreFamilies()) {
      form.setWaiting(family, true);
      form.setWaiting(family, true);
    }
    for (ShaftType type : RegistrationForm.typesOf(ShaftCategory.CRYSTAL)) {
      form.setCrystal(type, true);
    }
    form.setVanguard(true);

    Set<ShaftType> seen = new HashSet<>();
    for (ApiModels.Registration r : form.toList().registrations()) {
      for (ShaftType type : r.shaftTypes()) {
        assertTrue(seen.add(type), type + " twice");
      }
    }
    assertEquals(ShaftType.values().length, seen.size());
  }

  @Test
  void roundTripsTheServersExampleAsOneFamily() {
    ApiModels.RegistrationList server =
        new ApiModels.RegistrationList(
            List.of(
                new ApiModels.Registration(
                    ShaftCategory.VANGUARD, List.of(ShaftType.VANGUARD), null),
                new ApiModels.Registration(
                    ShaftCategory.GEMSTONE_ORE,
                    List.of(ShaftType.ONYX_1, ShaftType.ONYX_2),
                    Map.of(CorpseType.LAPIS, 2))));

    RegistrationForm form = RegistrationForm.from(server);

    assertTrue(form.vanguard());
    assertTrue(form.waiting("Onyx"));
    assertEquals(2, form.minimum("Onyx", CorpseType.LAPIS));
    assertEquals(server, form.toList());
  }

  @Test
  void oldPerTypeRequestsMergeIntoTheirFamilyKeepingTheHighestMinimum() {
    ApiModels.RegistrationList server =
        new ApiModels.RegistrationList(
            List.of(
                new ApiModels.Registration(
                    ShaftCategory.GEMSTONE_ORE,
                    List.of(ShaftType.JADE_1),
                    Map.of(CorpseType.LAPIS, 1, CorpseType.UMBER, 2)),
                new ApiModels.Registration(
                    ShaftCategory.GEMSTONE_ORE,
                    List.of(ShaftType.JADE_2),
                    Map.of(CorpseType.LAPIS, 2))));

    RegistrationForm form = RegistrationForm.from(server);

    assertEquals(1, form.queueCount());
    assertEquals(2, form.minimum("Jade", CorpseType.LAPIS));
    assertEquals(0, form.minimum("Jade", CorpseType.UMBER), "keyed minimums are dropped");
    ApiModels.Registration sent = form.toList().registrations().getFirst();
    assertEquals(List.of(ShaftType.JADE_1, ShaftType.JADE_2), sent.shaftTypes());
  }

  @Test
  void aSingleOldTypeTurnsOnItsWholeFamily() {
    RegistrationForm form =
        RegistrationForm.from(
            new ApiModels.RegistrationList(
                List.of(
                    new ApiModels.Registration(
                        ShaftCategory.GEMSTONE_ORE, List.of(ShaftType.AMBER_2), null))));

    assertEquals(
        List.of(ShaftType.AMBER_1, ShaftType.AMBER_2),
        form.toList().registrations().getFirst().shaftTypes());
  }

  @Test
  void ignoresUnknownOrMismatchedEntriesFromTheServer() {
    ApiModels.RegistrationList server =
        new ApiModels.RegistrationList(
            java.util.Arrays.asList(
                null,
                new ApiModels.Registration(
                    ShaftCategory.CRYSTAL, java.util.Arrays.asList(null, ShaftType.ONYX_1), null)));

    assertEquals(0, RegistrationForm.from(server).queueCount());
    assertEquals(0, RegistrationForm.from(null).queueCount());
  }

  @Test
  void minimumsOnlyApplyWhileWaitingAndAreClamped() {
    RegistrationForm form = new RegistrationForm();
    form.setMinimum("Amber", CorpseType.LAPIS, 3);
    assertFalse(form.waiting("Amber"));
    assertEquals(0, form.minimum("Amber", CorpseType.LAPIS));

    form.setWaiting("Amber", true);
    form.setMinimum("Amber", CorpseType.LAPIS, 99);
    form.setMinimum("Amber", CorpseType.UMBER, -4);
    assertEquals(4, form.minimum("Amber", CorpseType.LAPIS));
    assertEquals(0, form.minimum("Amber", CorpseType.UMBER));

    form.setWaiting("Amber", false);
    form.setWaiting("Amber", true);
    assertEquals(0, form.minimum("Amber", CorpseType.LAPIS));
  }

  @Test
  void refusesATypeFromTheWrongCategory() {
    RegistrationForm form = new RegistrationForm();
    assertThrows(IllegalArgumentException.class, () -> form.setCrystal(ShaftType.ONYX_1, true));
  }

  @Test
  void refusesAnUnknownFamily() {
    RegistrationForm form = new RegistrationForm();
    assertThrows(IllegalArgumentException.class, () -> form.setWaiting("Vanguard", true));
    assertThrows(
        IllegalArgumentException.class, () -> form.setMinimum("Ruby Crystal", CorpseType.LAPIS, 1));
  }

  @Test
  void gemOreFamiliesGroupTheNumberedShafts() {
    List<String> families = RegistrationForm.gemOreFamilies();
    assertEquals(16, families.size());
    assertEquals(List.of("Topaz", "Sapphire", "Amethyst", "Amber", "Jade"), families.subList(0, 5));
    assertTrue(families.containsAll(List.of("Titanium", "Umber", "Tungsten", "Littlefoot's Den")));
    assertEquals(
        List.of(ShaftType.JADE_1, ShaftType.JADE_2), RegistrationForm.typesOfFamily("Jade"));
    assertEquals(List.of(ShaftType.OPAL), RegistrationForm.typesOfFamily("Opal"));
  }

  @Test
  void typesOfListsEveryCategory() {
    assertEquals(List.of(ShaftType.VANGUARD), RegistrationForm.typesOf(ShaftCategory.VANGUARD));
    assertEquals(7, RegistrationForm.typesOf(ShaftCategory.CRYSTAL).size());
    assertEquals(26, RegistrationForm.typesOf(ShaftCategory.GEMSTONE_ORE).size());
  }

  @Test
  void onlyLapisTakesAMinimum() {
    RegistrationForm form = new RegistrationForm();
    form.setWaiting("Jade", true);
    form.setMinimum("Jade", CorpseType.LAPIS, 4);
    form.setMinimum("Jade", CorpseType.UMBER, 2);
    form.setMinimum("Jade", CorpseType.TUNGSTEN, 1);

    assertEquals(4, form.minimum("Jade", CorpseType.LAPIS));
    assertEquals(0, form.minimum("Jade", CorpseType.UMBER));
    assertEquals(0, form.minimum("Jade", CorpseType.TUNGSTEN));
    assertEquals(4, form.maxMinimum("Jade", CorpseType.LAPIS));
    assertEquals(0, form.maxMinimum("Jade", CorpseType.UMBER));
    assertEquals(
        Map.of(CorpseType.LAPIS, 4), form.toList().registrations().getFirst().minCorpses());
  }

  @Test
  void neverSetsAVanguardMinimum() {
    RegistrationForm form = new RegistrationForm();
    form.setWaiting("Ruby", true);
    form.setMinimum("Ruby", CorpseType.VANGUARD, 2);
    assertEquals(0, form.minimum("Ruby", CorpseType.VANGUARD));
    assertEquals(0, form.maxMinimum("Ruby", CorpseType.VANGUARD));
    assertEquals(List.of(CorpseType.LAPIS), RegistrationForm.minimumCorpseTypes());
  }

  @Test
  void littlefootsDenTakesNoMinimums() {
    RegistrationForm form = new RegistrationForm();
    form.setWaiting("Littlefoot's Den", true);
    form.setMinimum("Littlefoot's Den", CorpseType.LAPIS, 2);
    assertFalse(RegistrationForm.takesMinimums("Littlefoot's Den"));
    assertTrue(RegistrationForm.takesMinimums("Jade"));
    assertEquals(0, form.minimum("Littlefoot's Den", CorpseType.LAPIS));
    assertEquals(
        List.of(ShaftType.LITTLEFOOTS_DEN), form.toList().registrations().getFirst().shaftTypes());
    assertEquals(null, form.toList().registrations().getFirst().minCorpses());
  }

  @Test
  void clampsOldServerMinimumsToTheCurrentRules() {
    RegistrationForm form =
        RegistrationForm.from(
            new ApiModels.RegistrationList(
                List.of(
                    new ApiModels.Registration(
                        ShaftCategory.GEMSTONE_ORE,
                        List.of(ShaftType.TOPAZ_1, ShaftType.TOPAZ_2),
                        Map.of(CorpseType.VANGUARD, 2, CorpseType.LAPIS, 5)),
                    new ApiModels.Registration(
                        ShaftCategory.GEMSTONE_ORE,
                        List.of(ShaftType.LITTLEFOOTS_DEN),
                        Map.of(CorpseType.UMBER, 1)))));

    assertEquals(0, form.minimum("Topaz", CorpseType.VANGUARD));
    assertEquals(4, form.minimum("Topaz", CorpseType.LAPIS));
    assertTrue(form.waiting("Littlefoot's Den"));
    assertEquals(0, form.minimum("Littlefoot's Den", CorpseType.LAPIS));
  }

  @Test
  void oresTakeNoMinimums() {
    RegistrationForm form = new RegistrationForm();
    for (String ore : List.of("Titanium", "Umber", "Tungsten")) {
      assertFalse(RegistrationForm.takesMinimums(ore), ore);
      form.setWaiting(ore, true);
      form.setMinimum(ore, CorpseType.LAPIS, 2);
      assertEquals(0, form.minimum(ore, CorpseType.LAPIS), ore);
    }
    // Old server data with an ore minimum is dropped, the registration stays.
    RegistrationForm loaded =
        RegistrationForm.from(
            new ApiModels.RegistrationList(
                List.of(
                    new ApiModels.Registration(
                        ShaftCategory.GEMSTONE_ORE,
                        List.of(ShaftType.UMBER),
                        Map.of(CorpseType.TUNGSTEN, 1)))));
    assertTrue(loaded.waiting("Umber"));
    assertEquals(null, loaded.toList().registrations().getFirst().minCorpses());
  }

  @Test
  void sliderPositionsSnapToWholeMinimums() {
    assertEquals(0, RegistrationForm.minimumAt(0.0));
    assertEquals(0, RegistrationForm.minimumAt(0.12));
    assertEquals(1, RegistrationForm.minimumAt(0.13));
    assertEquals(2, RegistrationForm.minimumAt(0.5));
    assertEquals(3, RegistrationForm.minimumAt(0.74));
    assertEquals(4, RegistrationForm.minimumAt(1.0));
    assertEquals(0, RegistrationForm.minimumAt(-3));
    assertEquals(4, RegistrationForm.minimumAt(7));
    for (int count = 0; count <= RegistrationForm.MAX_MINIMUM; count++) {
      assertEquals(count, RegistrationForm.minimumAt(RegistrationForm.positionOf(count)));
    }
    assertEquals(1.0, RegistrationForm.positionOf(9));
  }

  @Test
  void sliderLabelShowsTheMinimum() {
    assertEquals("0 Lapis", RegistrationForm.minimumLabel(0));
    assertEquals("1 Lapis", RegistrationForm.minimumLabel(1));
    assertEquals("4 Lapis", RegistrationForm.minimumLabel(4));
  }

  @Test
  void allowsAtMostThreeQueues() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setCrystal(ShaftType.OPAL_CRYSTAL, true);
    assertTrue(form.canWaitInMore());
    form.setWaiting("Onyx", true);

    assertEquals(RegistrationForm.MAX_QUEUES, form.queueCount());
    assertFalse(form.canWaitInMore());
  }

  @Test
  void usePointsIsOnByDefaultAndOnlySentWhenOff() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setWaiting("Jade", true);
    form.setUsesPoints("JADE", false);

    assertEquals(
        "{\"registrations\":["
            + "{\"category\":\"VANGUARD\",\"shaftTypes\":[\"VANGUARD\"]},"
            + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"JADE_1\",\"JADE_2\"],"
            + "\"usePoints\":false}]}",
        GSON.toJson(form.toList()));
    assertTrue(form.usesPoints("VANGUARD"));
  }

  @Test
  void crystalsSplitIntoTwoRequestsWhenUsePointsDiffers() {
    RegistrationForm form = new RegistrationForm();
    form.setCrystal(ShaftType.RUBY_CRYSTAL, true);
    form.setCrystal(ShaftType.ONYX_CRYSTAL, true);
    form.setUsesPoints(ShaftType.ONYX_CRYSTAL.queueKey(), false);

    List<ApiModels.Registration> sent = form.toList().registrations();

    assertEquals(2, sent.size());
    assertEquals(List.of(ShaftType.RUBY_CRYSTAL), sent.get(0).shaftTypes());
    assertTrue(sent.get(0).pointsOn());
    assertEquals(List.of(ShaftType.ONYX_CRYSTAL), sent.get(1).shaftTypes());
    assertFalse(sent.get(1).pointsOn());
  }

  @Test
  void usePointsSurvivesARoundTripThroughTheServer() {
    RegistrationForm form = new RegistrationForm();
    form.setCrystal(ShaftType.RUBY_CRYSTAL, true);
    form.setCrystal(ShaftType.ONYX_CRYSTAL, true);
    form.setWaiting("Jade", true);
    form.setUsesPoints("RUBY_CRYSTAL", false);
    form.setUsesPoints("JADE", false);

    RegistrationForm back =
        RegistrationForm.from(
            GSON.fromJson(GSON.toJson(form.toList()), ApiModels.RegistrationList.class));

    assertFalse(back.usesPoints("RUBY_CRYSTAL"));
    assertFalse(back.usesPoints("JADE"));
    assertTrue(back.usesPoints("ONYX_CRYSTAL"));
    assertEquals(GSON.toJson(form.toList()), GSON.toJson(back.toList()));
  }
}

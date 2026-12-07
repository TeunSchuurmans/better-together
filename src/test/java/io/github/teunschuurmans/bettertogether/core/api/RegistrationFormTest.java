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
  void buildsOneRequestPerCategoryAndOnePerGemOreType() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setCrystal(ShaftType.RUBY_CRYSTAL, true);
    form.setCrystal(ShaftType.ONYX_CRYSTAL, true);
    form.setWaiting(ShaftType.ONYX_1, true);
    form.setMinimum(ShaftType.ONYX_1, CorpseType.LAPIS, 2);
    form.setMinimum(ShaftType.ONYX_1, CorpseType.UMBER, 0);
    form.setWaiting(ShaftType.RUBY_1, true);

    assertEquals(
        JsonParser.parseString(
            "{\"registrations\":["
                + "{\"category\":\"VANGUARD\",\"shaftTypes\":[\"VANGUARD\"]},"
                + "{\"category\":\"CRYSTAL\",\"shaftTypes\":[\"RUBY_CRYSTAL\",\"ONYX_CRYSTAL\"]},"
                + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"RUBY_1\"]},"
                + "{\"category\":\"GEMSTONE_ORE\",\"shaftTypes\":[\"ONYX_1\"],"
                + "\"minCorpses\":{\"LAPIS\":2}}]}"),
        JsonParser.parseString(GSON.toJson(form.toList())));
    assertEquals(5, form.queueCount());
  }

  @Test
  void neverSendsTheSameTypeTwice() {
    RegistrationForm form = new RegistrationForm();
    for (ShaftType type : RegistrationForm.typesOf(ShaftCategory.GEMSTONE_ORE)) {
      form.setWaiting(type, true);
      form.setWaiting(type, true);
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
  void roundTripsTheServersExampleSplittingMultiTypeRequests() {
    ApiModels.RegistrationList server =
        new ApiModels.RegistrationList(
            List.of(
                new ApiModels.Registration(
                    ShaftCategory.VANGUARD, List.of(ShaftType.VANGUARD), null),
                new ApiModels.Registration(
                    ShaftCategory.GEMSTONE_ORE,
                    List.of(ShaftType.ONYX_1, ShaftType.ONYX_2),
                    Map.of(CorpseType.LAPIS, 1, CorpseType.TUNGSTEN, 1))));

    RegistrationForm form = RegistrationForm.from(server);

    assertTrue(form.vanguard());
    assertTrue(form.waiting(ShaftType.ONYX_1));
    assertTrue(form.waiting(ShaftType.ONYX_2));
    assertEquals(1, form.minimum(ShaftType.ONYX_2, CorpseType.TUNGSTEN));
    assertEquals(0, form.minimum(ShaftType.ONYX_2, CorpseType.UMBER));
    assertEquals(3, form.toList().registrations().size());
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
    form.setMinimum(ShaftType.AMBER_1, CorpseType.LAPIS, 3);
    assertFalse(form.waiting(ShaftType.AMBER_1));
    assertEquals(0, form.minimum(ShaftType.AMBER_1, CorpseType.LAPIS));

    form.setWaiting(ShaftType.AMBER_1, true);
    form.setMinimum(ShaftType.AMBER_1, CorpseType.LAPIS, 99);
    form.setMinimum(ShaftType.AMBER_1, CorpseType.UMBER, -4);
    assertEquals(RegistrationForm.MAX_MINIMUM, form.minimum(ShaftType.AMBER_1, CorpseType.LAPIS));
    assertEquals(0, form.minimum(ShaftType.AMBER_1, CorpseType.UMBER));

    form.setWaiting(ShaftType.AMBER_1, false);
    form.setWaiting(ShaftType.AMBER_1, true);
    assertEquals(0, form.minimum(ShaftType.AMBER_1, CorpseType.LAPIS));
  }

  @Test
  void refusesATypeFromTheWrongCategory() {
    RegistrationForm form = new RegistrationForm();
    assertThrows(IllegalArgumentException.class, () -> form.setCrystal(ShaftType.ONYX_1, true));
    assertThrows(
        IllegalArgumentException.class, () -> form.setWaiting(ShaftType.RUBY_CRYSTAL, true));
  }

  @Test
  void typesOfListsEveryCategory() {
    assertEquals(List.of(ShaftType.VANGUARD), RegistrationForm.typesOf(ShaftCategory.VANGUARD));
    assertEquals(7, RegistrationForm.typesOf(ShaftCategory.CRYSTAL).size());
    assertEquals(26, RegistrationForm.typesOf(ShaftCategory.GEMSTONE_ORE).size());
  }
}

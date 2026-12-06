package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** US-25: count corpses per type, once each, and reset on leaving. */
class CorpseCounterTest {
  private final CorpseCounter counter = new CorpseCounter();

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({
    "LAPIS_ARMOR_HELMET, LAPIS",
    "ARMOR_OF_YOG_HELMET, UMBER",
    "MINERAL_HELMET, TUNGSTEN",
    "VANGUARD_HELMET, VANGUARD",
  })
  void findsCorpseTypeByHelmet(String helmetId, CorpseType expected) {
    assertEquals(Optional.of(expected), CorpseType.fromHelmetId(helmetId));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "DIVER_HELMET", "lapis_armor_helmet"})
  void ignoresOtherHelmets(String helmetId) {
    assertTrue(CorpseType.fromHelmetId(helmetId).isEmpty());
  }

  @Test
  void startsEmpty() {
    assertEquals(0, counter.total());
    assertEquals("", counter.summary());
    counter.counts().values().forEach(count -> assertEquals(0, count));
  }

  @Test
  void countsEachCorpseOnce() {
    UUID first = UUID.randomUUID();
    assertTrue(counter.record(first, CorpseType.LAPIS));
    assertFalse(counter.record(first, CorpseType.LAPIS));
    counter.record(UUID.randomUUID(), CorpseType.LAPIS);
    counter.record(UUID.randomUUID(), CorpseType.TUNGSTEN);
    assertEquals(2, counter.counts().get(CorpseType.LAPIS));
    assertEquals(1, counter.counts().get(CorpseType.TUNGSTEN));
    assertEquals(0, counter.counts().get(CorpseType.UMBER));
    assertEquals(3, counter.total());
  }

  @Test
  void summaryListsNonZeroTypesInFixedOrder() {
    counter.record(UUID.randomUUID(), CorpseType.TUNGSTEN);
    counter.record(UUID.randomUUID(), CorpseType.LAPIS);
    counter.record(UUID.randomUUID(), CorpseType.LAPIS);
    assertEquals("Lapis 2 · Tungsten 1", counter.summary());
  }

  @Test
  void resetForgetsEverything() {
    UUID id = UUID.randomUUID();
    counter.record(id, CorpseType.VANGUARD);
    counter.reset();
    assertEquals(0, counter.total());
    assertTrue(counter.record(id, CorpseType.VANGUARD));
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> counter.record(null, CorpseType.LAPIS));
    assertThrows(NullPointerException.class, () -> counter.record(UUID.randomUUID(), null));
    assertThrows(NullPointerException.class, () -> CorpseType.fromHelmetId(null));
  }
}

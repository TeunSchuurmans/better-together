package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** US-03 and US-24: what the HUD shows. */
class ShaftHudTest {
  private final List<Corpse> corpses = List.of();

  @Test
  void showsNothingOutsideShaft() {
    assertEquals(List.of(), ShaftHud.lines(Optional.empty(), corpses));
  }

  @Test
  void showsTypeAndCategory() {
    assertEquals(
        List.of("Onyx 1 · gem/ore"), ShaftHud.lines(Optional.of(ShaftType.ONYX_1), corpses));
    assertEquals(
        List.of("Vanguard · Vanguard"), ShaftHud.lines(Optional.of(ShaftType.VANGUARD), corpses));
    assertEquals(
        List.of("Jasper Crystal · crystal"),
        ShaftHud.lines(Optional.of(ShaftType.JASPER_CRYSTAL), corpses));
  }

  @Test
  void addsCorpseLineWhenShaftHasCorpses() {
    assertEquals(
        List.of("Onyx 1 · gem/ore", "Corpses: Lapis 1"),
        ShaftHud.lines(
            Optional.of(ShaftType.ONYX_1), List.of(new Corpse(CorpseType.LAPIS, false))));
  }
}

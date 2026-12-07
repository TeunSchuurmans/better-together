package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The queue HUD shows one block per shaft the player waits for. */
class QueueHudTest {
  @Test
  void showsNothingWhenNotWaiting() {
    assertTrue(QueueHud.from(new RegistrationForm().toList()).isEmpty());
    assertTrue(QueueHud.from(null).isEmpty());
  }

  @Test
  void showsOneBlockPerShaftInListOrder() {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setCrystal(ShaftType.OPAL_CRYSTAL, true);
    form.setWaiting("Jade", true);
    form.setMinimum("Jade", CorpseType.LAPIS, 2);
    form.setMinimum("Jade", CorpseType.TUNGSTEN, 1);
    form.setWaiting("Umber", true);

    List<QueueHud.Waiting> blocks = QueueHud.from(form.toList());

    assertEquals(
        List.of("Opal Crystal", "Jade", "Umber", "Vanguard"),
        blocks.stream().map(QueueHud.Waiting::shaft).toList());
    assertEquals(List.of("Jade | 2l, 1t", "Queue: -", "Status: registered"), blocks.get(1).lines());
    assertEquals("Umber", blocks.get(2).lines().getFirst());
    assertEquals("Vanguard", blocks.get(3).lines().getFirst());
  }

  @Test
  void colorsTheShaftAndEachCorpseMinimum() {
    RegistrationForm form = new RegistrationForm();
    form.setWaiting("Jade", true);
    form.setMinimum("Jade", CorpseType.LAPIS, 2);
    form.setMinimum("Jade", CorpseType.TUNGSTEN, 1);

    QueueHud.Waiting jade = QueueHud.from(form.toList()).getFirst();

    int gray = QueueHud.SEPARATOR_COLOR;
    assertEquals(
        List.of(
            new QueueHud.Part("Jade", 0x55FF55),
            new QueueHud.Part(" | ", gray),
            new QueueHud.Part("2l", ShaftColors.of(CorpseType.LAPIS)),
            new QueueHud.Part(", ", gray),
            new QueueHud.Part("1t", ShaftColors.of(CorpseType.TUNGSTEN))),
        jade.title());
  }

  @Test
  void numbersAQueuePosition() {
    QueueHud.Waiting waiting =
        new QueueHud.Waiting("Ruby Crystal", 0xFF5555, List.of(), "532", "waiting");
    assertEquals(List.of("Ruby Crystal", "Queue: #532", "Status: waiting"), waiting.lines());
  }

  @Test
  void sampleShowsAShaftWithCorpsesAndOneWithout() {
    List<QueueHud.Waiting> sample = QueueHud.sample();

    assertEquals(
        List.of("Jade | 2l, 1t", "Queue: #12", "Status: registered"), sample.get(0).lines());
    assertEquals("Vanguard", sample.get(1).lines().get(0));
  }
}

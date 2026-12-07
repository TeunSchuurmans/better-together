package io.github.teunschuurmans.bettertogether.core.text;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GradientTest {
  @Test
  void runsFromTheFirstToTheLastColour() {
    int[] colors = Gradient.colors("abc", 0x000000, 0xFF8040);

    assertArrayEquals(new int[] {0x000000, 0x804020, 0xFF8040}, colors);
  }

  @Test
  void oneCharacterGetsTheStartColour() {
    assertArrayEquals(new int[] {0x123456}, Gradient.colors("x", 0x123456, 0xFFFFFF));
  }

  @Test
  void emptyTextHasNoColours() {
    assertEquals(0, Gradient.colors("", 0x000000, 0xFFFFFF).length);
  }
}

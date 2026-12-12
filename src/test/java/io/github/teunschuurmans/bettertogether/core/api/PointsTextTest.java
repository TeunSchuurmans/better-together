package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PointsTextTest {
  @Test
  void showsTheBalanceOutOfTheCap() {
    assertEquals("Points: 4 / 20", PointsText.balance(4));
    assertEquals("Points: -", PointsText.balance(null));
  }

  @Test
  void tellsHowManyPointsWereUsed() {
    assertEquals("You used 1 point to get ahead. 0 left.", PointsText.used(1, 0).plain());
  }

  @Test
  void explanationIsTheApprovedText() {
    assertTrue(PointsText.EXPLANATION.startsWith("You earn 1 point for every player who joins"));
    assertTrue(PointsText.EXPLANATION.endsWith("You can hold up to 20 points."));
  }
}

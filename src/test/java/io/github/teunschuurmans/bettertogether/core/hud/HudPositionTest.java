package io.github.teunschuurmans.bettertogether.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.teunschuurmans.bettertogether.core.hud.HudPosition.Corner;
import io.github.teunschuurmans.bettertogether.core.hud.HudPosition.Point;
import org.junit.jupiter.api.Test;

/** US-26: drag to move, scroll to scale, anchored to the nearest corner, never off screen. */
class HudPositionTest {
  private static final int W = 480;
  private static final int H = 270;

  @Test
  void topLeftOffsetsAreTheTopLeftPixel() {
    assertEquals(new Point(4, 60), HudPosition.DEFAULT.place(W, H, 100, 40));
  }

  @Test
  void droppedNearTheBottomRightAnchorsThere() {
    HudPosition position = HudPosition.dropped(370, 220, 100, 40, W, H, 1.0f);

    assertEquals(new HudPosition(Corner.BOTTOM_RIGHT, 10, 10, 1.0f), position);
    assertEquals(new Point(370, 220), position.place(W, H, 100, 40));
  }

  @Test
  void anchoredPositionFollowsItsCornerWhenTheScreenGrows() {
    HudPosition position = HudPosition.dropped(370, 220, 100, 40, W, H, 1.0f);

    assertEquals(new Point(530, 310), position.place(640, 360, 100, 40));
  }

  @Test
  void droppedNearTheTopRightKeepsTheTopOffset() {
    HudPosition position = HudPosition.dropped(300, 5, 100, 40, W, H, 1.0f);

    assertEquals(new HudPosition(Corner.TOP_RIGHT, 80, 5, 1.0f), position);
  }

  @Test
  void neverLeavesTheScreen() {
    HudPosition position = HudPosition.dropped(-50, 900, 100, 40, W, H, 1.0f);

    assertEquals(new Point(0, H - 40), position.place(W, H, 100, 40));
    // A smaller window later still shows the whole element.
    assertEquals(new Point(0, 0), new HudPosition(Corner.TOP_LEFT, 900, 900, 1).place(W, H, W, H));
  }

  @Test
  void scrollChangesTheScaleInStepsWithinLimits() {
    assertEquals(1.2f, HudPosition.DEFAULT.scaled(2).scale());
    assertEquals(0.9f, HudPosition.DEFAULT.scaled(-1).scale());
    assertEquals(HudPosition.MAX_SCALE, HudPosition.DEFAULT.scaled(100).scale());
    assertEquals(HudPosition.MIN_SCALE, HudPosition.DEFAULT.scaled(-100).scale());
  }

  @Test
  void unknownCornerNameFallsBackToTopLeft() {
    assertEquals(Corner.BOTTOM_LEFT, Corner.parse("bottom_left"));
    assertEquals(Corner.TOP_LEFT, Corner.parse("middle"));
    assertEquals(Corner.TOP_LEFT, Corner.parse(null));
  }
}

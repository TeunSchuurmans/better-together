package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;

/** What the mod tells the player about points (balancing, approved by Teun 2026-12-12). */
public final class PointsText {
  /** Most points a player can hold; the server clamps to it. */
  public static final int MAX = 20;

  /** The explanation on the settings tab, word for word as Teun approved it. */
  public static final String EXPLANATION =
      "You earn 1 point for every player who joins your shaft through Better Together. Each point"
          + " counts as 10 minutes of extra waiting time, so helping others gets you a shaft"
          + " sooner. When you get a shaft, you only use the points you needed to get ahead. If"
          + " you would have been first anyway, you keep them all. Untick \"Use points\" on a"
          + " queue to save your points for another one. You can hold up to 20 points.";

  private PointsText() {}

  /** The balance line, for example "Points: 4 / 20", or a dash before the server said. */
  public static String balance(Integer points) {
    return "Points: " + (points == null ? "-" : points + " / " + MAX);
  }

  /** The chat line after spending, for example "You used 2 points to get ahead. 3 left." */
  public static ChatLine used(int spent, int left) {
    return ChatLine.info()
        .text("You used ")
        .value(spent + (spent == 1 ? " point" : " points"))
        .text(" to get ahead. ")
        .value(String.valueOf(left))
        .text(" left.")
        .build();
  }
}

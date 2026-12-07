package io.github.teunschuurmans.bettertogether.core.text;

import java.util.Objects;

/** Spreads a colour gradient over the characters of a text, for the chat prefix. */
public final class Gradient {
  private Gradient() {}

  /**
   * One RGB colour per character of {@code text}, going evenly from {@code from} to {@code to}. The
   * first character gets {@code from} and the last gets {@code to}; a one-character text gets
   * {@code from}.
   */
  public static int[] colors(String text, int from, int to) {
    Objects.requireNonNull(text, "text");
    int length = text.length();
    int[] colors = new int[length];
    for (int i = 0; i < length; i++) {
      double t = length == 1 ? 0 : (double) i / (length - 1);
      colors[i] = mix(from, to, t);
    }
    return colors;
  }

  private static int mix(int from, int to, double t) {
    int red = channel(from >> 16, to >> 16, t);
    int green = channel(from >> 8, to >> 8, t);
    int blue = channel(from, to, t);
    return red << 16 | green << 8 | blue;
  }

  private static int channel(int from, int to, double t) {
    int a = from & 0xFF;
    int b = to & 0xFF;
    return (int) Math.round(a + (b - a) * t);
  }
}

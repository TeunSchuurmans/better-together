package io.github.teunschuurmans.bettertogether.core.text;

import java.util.Objects;
import java.util.regex.Pattern;

/** Helpers for the legacy {@code §} formatting codes that Hypixel uses in chat and scoreboards. */
public final class FormattingCodes {
  /** A section sign followed by a colour, style, reset or hex-marker code, in any case. */
  private static final Pattern CODE = Pattern.compile("(?i)§[0-9a-fk-orx]");

  private FormattingCodes() {}

  /**
   * Removes every formatting code from {@code text}, leaving the plain text a player reads.
   *
   * <p>A section sign that is not followed by a valid code is kept as it is.
   */
  public static String strip(String text) {
    Objects.requireNonNull(text, "text");
    return CODE.matcher(text).replaceAll("");
  }
}

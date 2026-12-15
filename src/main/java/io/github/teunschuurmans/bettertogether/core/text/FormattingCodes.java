package io.github.teunschuurmans.bettertogether.core.text;

import java.util.Objects;
import java.util.regex.Pattern;

/** Helpers for the legacy {@code §} formatting codes that Hypixel uses in chat and scoreboards. */
public final class FormattingCodes {
  /** A section sign followed by a colour, style, reset or hex-marker code, in any case. */
  private static final Pattern CODE = Pattern.compile("(?i)§[0-9a-fk-orx]");

  /** A section sign and whatever character follows it, or a section sign at the very end. */
  private static final Pattern ANY_CODE = Pattern.compile("(?s)§.?");

  private FormattingCodes() {}

  /**
   * Removes every section sign together with the character after it, valid code or not, the way the
   * game hides them when it draws the text.
   *
   * <p>Use this for the sidebar: Hypixel puts a unique, often invalid, code such as {@code §u}
   * between each line's team prefix and suffix, which can land inside a word, for example {@code
   * 12/15/26 m10§u2DE AQUA_2}.
   */
  public static String stripAll(String text) {
    Objects.requireNonNull(text, "text");
    return ANY_CODE.matcher(text).replaceAll("");
  }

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

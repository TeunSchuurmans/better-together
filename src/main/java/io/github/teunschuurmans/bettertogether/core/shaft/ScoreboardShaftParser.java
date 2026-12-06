package io.github.teunschuurmans.bettertogether.core.shaft;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the mineshaft code from the scoreboard sidebar.
 *
 * <p>Inside a Glacite mineshaft Hypixel ends the sidebar's date and server line with the shaft
 * code, for example {@code 12/06/2026 m119AB ONYX_1}. Outside a shaft that line has no code.
 */
public final class ScoreboardShaftParser {
  /** Date, server id, then a four-letter prefix, underscore and one-character suffix. */
  private static final Pattern SERVER_LINE =
      Pattern.compile("^\\d{2}/\\d{2}/\\d{2,4}\\s+\\S+\\s+([A-Z]{4}_[0-9A-Z])$");

  private ScoreboardShaftParser() {}

  /**
   * Returns the raw shaft code from the first sidebar line that carries one, such as {@code
   * ONYX_1}. Formatting codes and surrounding whitespace are ignored.
   */
  public static Optional<String> findCode(List<String> sidebarLines) {
    Objects.requireNonNull(sidebarLines, "sidebarLines");
    for (String line : sidebarLines) {
      Matcher matcher = SERVER_LINE.matcher(FormattingCodes.strip(line).strip());
      if (matcher.matches()) {
        return Optional.of(matcher.group(1));
      }
    }
    return Optional.empty();
  }
}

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
      Pattern.compile("^\\d{2}/\\d{2}/\\d{2,4}\\s+(\\S+)\\s+([A-Z]{4}_[0-9A-Z])$");

  /** The server id as the backend accepts it, for example {@code m119AB}. */
  private static final Pattern SERVER_ID = Pattern.compile("^[A-Za-z0-9]{1,16}$");

  private ScoreboardShaftParser() {}

  /**
   * Returns the raw shaft code from the first sidebar line that carries one, such as {@code
   * ONYX_1}. Formatting codes, valid or not, and surrounding whitespace are ignored.
   */
  public static Optional<String> findCode(List<String> sidebarLines) {
    Objects.requireNonNull(sidebarLines, "sidebarLines");
    for (String line : sidebarLines) {
      Matcher matcher = SERVER_LINE.matcher(FormattingCodes.stripAll(line).strip());
      if (matcher.matches()) {
        return Optional.of(matcher.group(2));
      }
    }
    return Optional.empty();
  }

  /**
   * Returns the Hypixel server id from the same line, such as {@code m119AB}, so the backend can
   * tell two shafts of the same type apart. Empty outside a shaft or when the id looks odd.
   */
  public static Optional<String> findServer(List<String> sidebarLines) {
    Objects.requireNonNull(sidebarLines, "sidebarLines");
    for (String line : sidebarLines) {
      Matcher matcher = SERVER_LINE.matcher(FormattingCodes.stripAll(line).strip());
      if (matcher.matches()) {
        String server = matcher.group(1);
        return SERVER_ID.matcher(server).matches() ? Optional.of(server) : Optional.empty();
      }
    }
    return Optional.empty();
  }
}

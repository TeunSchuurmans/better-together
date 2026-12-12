package io.github.teunschuurmans.bettertogether.core.text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * What the About tab shows: the mod's name, version, description, authors, license and links, as
 * read from the mod's metadata. Missing values get a safe default, and a missing link is null so
 * the screen can leave its button out.
 */
public record AboutText(
    String name,
    String version,
    String description,
    List<String> authors,
    String license,
    String sourceUrl,
    String issuesUrl) {

  /** Fills in defaults for missing values and drops blank links. */
  public AboutText {
    name = orElse(name, "Better Together");
    version = orElse(version, "dev");
    description = orElse(description, "");
    authors = authors == null ? List.of() : authors.stream().filter(a -> !isBlank(a)).toList();
    license = orElse(license, "");
    sourceUrl = isBlank(sourceUrl) ? null : sourceUrl.trim();
    issuesUrl = isBlank(issuesUrl) ? null : issuesUrl.trim();
  }

  /** The heading, such as {@code Better Together v0.5.1}. */
  public String heading() {
    return name + " v" + version;
  }

  /** The credits line, such as {@code Made by TeunSchuurmans · MIT License}. */
  public String credits() {
    List<String> parts = new ArrayList<>();
    if (!authors.isEmpty()) {
      parts.add("Made by " + String.join(", ", authors));
    }
    if (!license.isEmpty()) {
      parts.add(license + " License");
    }
    return String.join(" · ", parts);
  }

  /**
   * Splits {@code text} into lines no wider than {@code maxWidth}, breaking between words. A word
   * wider than the limit gets a line of its own.
   *
   * @param width measures a piece of text, such as the game font's width
   */
  public static List<String> wrap(String text, int maxWidth, ToIntFunction<String> width) {
    List<String> lines = new ArrayList<>();
    StringBuilder line = new StringBuilder();
    for (String word : text.trim().split("\\s+")) {
      if (word.isEmpty()) {
        continue;
      }
      if (line.isEmpty()) {
        line.append(word);
      } else if (width.applyAsInt(line + " " + word) <= maxWidth) {
        line.append(' ').append(word);
      } else {
        lines.add(line.toString());
        line.setLength(0);
        line.append(word);
      }
    }
    if (!line.isEmpty()) {
      lines.add(line.toString());
    }
    return lines;
  }

  private static String orElse(String value, String fallback) {
    return isBlank(value) ? fallback : value.trim();
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}

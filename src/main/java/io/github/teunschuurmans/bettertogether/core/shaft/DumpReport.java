package io.github.teunschuurmans.bettertogether.core.shaft;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Builds the text of {@code /bettertogether dump}: what the mod reads and what it makes of it, so a
 * player can report a shaft it gets wrong. The report is shown in the player's own chat only.
 */
public final class DumpReport {
  private DumpReport() {}

  /** The report lines, ready to print one per chat line. */
  public static List<String> lines(
      List<String> sidebarLines, Optional<ShaftType> current, List<String> tabLines) {
    Objects.requireNonNull(sidebarLines, "sidebarLines");
    Objects.requireNonNull(current, "current");
    Objects.requireNonNull(tabLines, "tabLines");
    List<String> lines = new ArrayList<>();
    lines.add("Better Together dump");
    lines.add("Sidebar (" + sidebarLines.size() + " lines):");
    for (String line : sidebarLines) {
      lines.add("  " + FormattingCodes.strip(line));
    }
    Optional<String> code = ScoreboardShaftParser.findCode(sidebarLines);
    lines.add("Shaft code: " + code.orElse("none"));
    lines.add(
        "Parsed type: "
            + code.flatMap(ShaftType::fromCode)
                .map(type -> type.displayName() + " (" + type.category().label() + ")")
                .orElse(code.isPresent() ? "unknown code" : "none"));
    lines.add("Tracked shaft: " + current.map(ShaftType::displayName).orElse("none"));
    lines.add("Tab list: " + tabLines.size() + " lines");
    String summary = TabListCorpseParser.summary(TabListCorpseParser.parse(tabLines));
    lines.add("Corpses (tab list): " + (summary.isEmpty() ? "none" : summary));
    return List.copyOf(lines);
  }
}

package io.github.teunschuurmans.bettertogether.core.shaft;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Builds the text of {@code /bettertogether dump}: what the mod reads and what it makes of it, so a
 * player can report a shaft it gets wrong. The report is shown in the player's own chat only.
 */
public final class DumpReport {
  /** A head item seen on a nearby armour stand: its SkyBlock id, or empty when it has none. */
  public record Helmet(Optional<String> skyblockId, double distance) {
    public Helmet {
      Objects.requireNonNull(skyblockId, "skyblockId");
    }
  }

  private DumpReport() {}

  /** The report lines, ready to print one per chat line. */
  public static List<String> lines(
      List<String> sidebarLines,
      Optional<ShaftType> current,
      CorpseCounter corpses,
      int armourStandsLoaded,
      List<Helmet> nearbyHelmets) {
    Objects.requireNonNull(sidebarLines, "sidebarLines");
    Objects.requireNonNull(current, "current");
    Objects.requireNonNull(corpses, "corpses");
    Objects.requireNonNull(nearbyHelmets, "nearbyHelmets");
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
    String summary = corpses.summary();
    lines.add("Corpses counted: " + (summary.isEmpty() ? "none" : summary));
    lines.add("Armour stands loaded: " + armourStandsLoaded);
    lines.add("Armour stand helmets nearby (" + nearbyHelmets.size() + "):");
    for (Helmet helmet : nearbyHelmets) {
      String id = helmet.skyblockId().orElse("no SkyBlock id");
      String corpse =
          helmet
              .skyblockId()
              .flatMap(CorpseType::fromHelmetId)
              .map(CorpseType::displayName)
              .orElse("-");
      lines.add(
          String.format(Locale.ROOT, "  %s -> %s, %.0f blocks", id, corpse, helmet.distance()));
    }
    return List.copyOf(lines);
  }
}

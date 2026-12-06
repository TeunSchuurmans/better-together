package io.github.teunschuurmans.bettertogether.core.shaft;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the corpses of the current shaft from the tab list.
 *
 * <p>Inside a shaft Hypixel's tab list has a {@code Frozen Corpses:} section with one line per
 * corpse, for example {@code Umber: NOT LOOTED}. It lists every corpse as soon as the player
 * enters, so no walking around is needed. A {@code xN} count after the name is also accepted in
 * case Hypixel groups corpses of one type.
 */
public final class TabListCorpseParser {
  private static final String HEADER = "Frozen Corpses:";
  private static final Pattern LINE =
      Pattern.compile("^(?<name>[A-Za-z]+)(?: x(?<count>\\d+))?: (?<state>.+)$");

  private TabListCorpseParser() {}

  /** The corpses listed under {@code Frozen Corpses:}, or an empty list without that section. */
  public static List<Corpse> parse(List<String> tabLines) {
    Objects.requireNonNull(tabLines, "tabLines");
    List<Corpse> corpses = new ArrayList<>();
    boolean inSection = false;
    for (String raw : tabLines) {
      String line = FormattingCodes.strip(raw).strip();
      if (line.equals(HEADER)) {
        inSection = true;
        continue;
      }
      if (!inSection) {
        continue;
      }
      Matcher matcher = LINE.matcher(line);
      Optional<CorpseType> type =
          matcher.matches() ? CorpseType.fromName(matcher.group("name")) : Optional.empty();
      if (type.isEmpty()) {
        // A blank line or the next section's header ends the list.
        break;
      }
      int count = matcher.group("count") == null ? 1 : Integer.parseInt(matcher.group("count"));
      boolean looted = matcher.group("state").strip().equals("LOOTED");
      for (int i = 0; i < count; i++) {
        corpses.add(new Corpse(type.get(), looted));
      }
    }
    return List.copyOf(corpses);
  }

  /** The number of corpses per type, with every type present (zero when there are none). */
  public static Map<CorpseType, Integer> counts(List<Corpse> corpses) {
    Objects.requireNonNull(corpses, "corpses");
    Map<CorpseType, Integer> counts = new EnumMap<>(CorpseType.class);
    for (CorpseType type : CorpseType.values()) {
      counts.put(type, 0);
    }
    corpses.forEach(corpse -> counts.merge(corpse.type(), 1, Integer::sum));
    return counts;
  }

  /**
   * The counts as shown in the HUD, skipping types with none, for example {@code Umber 1 · Tungsten
   * 1}, followed by how many are already looted. Empty when there are no corpses.
   */
  public static String summary(List<Corpse> corpses) {
    StringJoiner joiner = new StringJoiner(" · ");
    counts(corpses)
        .forEach(
            (type, count) -> {
              if (count > 0) {
                joiner.add(type.displayName() + " " + count);
              }
            });
    long looted = corpses.stream().filter(Corpse::looted).count();
    return looted == 0 ? joiner.toString() : joiner + " (" + looted + " looted)";
  }
}

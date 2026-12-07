package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the queue HUD: one block per shaft the player waits for, so the wording is tested without
 * the game. Until the queue exists on the server (M3), the position is unknown and the status is
 * "registered".
 */
public final class QueueHud {
  /** Shown as the queue position until the server sends one. */
  public static final String NO_POSITION = "-";

  /** The status of a shaft the server has stored but has no queue for yet. */
  public static final String REGISTERED = "registered";

  private QueueHud() {}

  /** One shaft the player waits for, as three HUD lines. */
  public record Waiting(String shaft, String minimums, String position, String status) {
    /** For example {@code Jade | 2l, 1t}, {@code Queue: #532}, {@code Status: registered}. */
    public List<String> lines() {
      return List.of(
          minimums.isEmpty() ? shaft : shaft + " | " + minimums,
          "Queue: " + (position.equals(NO_POSITION) ? position : "#" + position),
          "Status: " + status);
    }
  }

  /**
   * The blocks for a registration list, in the order of the screen's shaft list. Crystal shafts get
   * a block each, gemstone and ore shafts one per gem or ore.
   */
  public static List<Waiting> from(ApiModels.RegistrationList list) {
    RegistrationForm form = RegistrationForm.from(list);
    List<Waiting> result = new ArrayList<>();
    for (ShaftChoice choice : ShaftChoice.all()) {
      if (choice.waiting(form)) {
        String minimums = choice.isGemOre() ? minimums(form, choice.family()) : "";
        result.add(new Waiting(choice.name(), minimums, NO_POSITION, REGISTERED));
      }
    }
    return List.copyOf(result);
  }

  /** Non-zero corpse minimums as count and first letter, for example {@code 2l, 1t}. */
  static String minimums(RegistrationForm form, String family) {
    List<String> parts = new ArrayList<>();
    for (CorpseType corpse : RegistrationForm.minimumCorpseTypes()) {
      int count = form.minimum(family, corpse);
      if (count > 0) {
        parts.add(count + corpse.displayName().substring(0, 1).toLowerCase(Locale.ROOT));
      }
    }
    return String.join(", ", parts);
  }
}

package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds the queue HUD: one block per shaft the player waits for, so the wording is tested without
 * the game. Places and status come from the live queue (M3); without it the status says offline.
 */
public final class QueueHud {
  /** Shown as the queue position until the server sends one. */
  public static final String NO_POSITION = "-";

  /** The status of a shaft the server has stored but has no queue for yet. */
  public static final String REGISTERED = "registered";

  private QueueHud() {}

  /** Colour (RGB) of the separators between the shaft name and its corpse minimums. */
  public static final int SEPARATOR_COLOR = 0xAAAAAA;

  /** A piece of HUD text in one colour (RGB). */
  public record Part(String text, int color) {}

  /**
   * One shaft the player waits for, as three HUD lines. The shaft name and each corpse minimum
   * carry their colour from {@link ShaftColors}, as on the screen.
   */
  public record Waiting(
      String shaft, int shaftColor, List<Part> minimums, String position, String status) {
    public Waiting {
      minimums = List.copyOf(minimums);
    }

    /** For example {@code Jade | 2l, 1t}, {@code Queue: #532}, {@code Status: registered}. */
    public List<String> lines() {
      StringBuilder first = new StringBuilder();
      title().forEach(part -> first.append(part.text()));
      return List.of(
          first.toString(),
          "Queue: " + (position.equals(NO_POSITION) ? position : "#" + position),
          "Status: " + status);
    }

    /** The first line in coloured parts: the shaft name, then each corpse minimum. */
    public List<Part> title() {
      List<Part> parts = new ArrayList<>();
      parts.add(new Part(shaft, shaftColor));
      for (int i = 0; i < minimums.size(); i++) {
        parts.add(new Part(i == 0 ? " | " : ", ", SEPARATOR_COLOR));
        parts.add(minimums.get(i));
      }
      return List.copyOf(parts);
    }
  }

  /**
   * The blocks for a registration list, in the order of the screen's shaft list. Crystal shafts get
   * a block each, gemstone and ore shafts one per gem or ore.
   */
  public static List<Waiting> from(ApiModels.RegistrationList list) {
    return from(list, null, true);
  }

  /** Shown while the live queue is not connected (US-27: no old places). */
  public static final String OFFLINE = "offline";

  /**
   * The blocks with the live places from the server's last {@code queues} message (US-27). While
   * {@code live} is false every block says offline and shows no place.
   */
  public static List<Waiting> from(
      ApiModels.RegistrationList list, WsModels.Queues queues, boolean live) {
    RegistrationForm form = RegistrationForm.from(list);
    Map<String, WsModels.QueueEntry> places = new HashMap<>();
    if (live && queues != null && queues.queues() != null) {
      for (WsModels.QueueEntry entry : queues.queues()) {
        places.put(entry.queue(), entry);
      }
    }
    List<Waiting> result = new ArrayList<>();
    for (ShaftChoice choice : ShaftChoice.all()) {
      if (choice.waiting(form)) {
        List<Part> minimums = choice.isGemOre() ? minimums(form, choice.family()) : List.of();
        WsModels.QueueEntry place = places.get(choice.queueKey());
        String position =
            place == null || place.position() == null
                ? NO_POSITION
                : String.valueOf(place.position());
        String status = !live ? OFFLINE : place == null ? REGISTERED : status(place.status());
        result.add(new Waiting(choice.name(), ShaftColors.of(choice), minimums, position, status));
      }
    }
    return List.copyOf(result);
  }

  /** The server's status as the HUD words it: waiting, invite pending or paused. */
  static String status(String serverStatus) {
    return serverStatus == null
        ? REGISTERED
        : serverStatus.toLowerCase(Locale.ROOT).replace('_', ' ');
  }

  /**
   * Example blocks for the HUD editor, so the player can place the HUD before they wait for
   * anything: a gemstone shaft with corpse minimums and a crystal shaft.
   */
  public static List<Waiting> sample() {
    return List.of(
        new Waiting(
            "Jade",
            colorOf("Jade"),
            List.of(
                new Part("2l", ShaftColors.of(CorpseType.LAPIS)),
                new Part("1t", ShaftColors.of(CorpseType.TUNGSTEN))),
            "12",
            REGISTERED),
        new Waiting("Vanguard", colorOf("Vanguard"), List.of(), NO_POSITION, REGISTERED));
  }

  private static int colorOf(String name) {
    return ShaftChoice.all().stream()
        .filter(choice -> choice.name().equals(name))
        .findFirst()
        .map(ShaftColors::of)
        .orElseThrow();
  }

  /** Non-zero corpse minimums as count and first letter, for example {@code 2l} and {@code 1t}. */
  static List<Part> minimums(RegistrationForm form, String family) {
    List<Part> parts = new ArrayList<>();
    for (CorpseType corpse : RegistrationForm.minimumCorpseTypes()) {
      int count = form.minimum(family, corpse);
      if (count > 0) {
        parts.add(
            new Part(
                count + corpse.displayName().substring(0, 1).toLowerCase(Locale.ROOT),
                ShaftColors.of(corpse)));
      }
    }
    return parts;
  }
}

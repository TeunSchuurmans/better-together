package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the registration screen edits (US-07, US-08): Vanguard on or off, a set of crystal types,
 * and per gem/ore family whether the player waits for it and its Lapis corpse minimum. A family is
 * one gem or ore (Jade covers Jade 1 and Jade 2) and is sent as one request with all its shaft
 * types. Each family has exactly one entry, so the screen can never produce two requests for the
 * same gem or ore; to change the minimums the player edits that entry.
 */
public final class RegistrationForm {
  /** Highest Lapis corpse minimum. */
  public static final int MAX_MINIMUM = 4;

  /** Littlefoot's Den has no corpse minimums. */
  private static final String LITTLEFOOTS_DEN = ShaftType.LITTLEFOOTS_DEN.family();

  private boolean vanguard;
  private final Set<ShaftType> crystals = EnumSet.noneOf(ShaftType.class);
  private final Map<String, Map<CorpseType, Integer>> gemOre = new LinkedHashMap<>();
  // Queue keys (VANGUARD, RUBY_CRYSTAL, JADE, ...) where the player unticked "Use points".
  private final Set<String> pointsOff = new HashSet<>();

  /** Shaft types of one category, in enum order. */
  public static List<ShaftType> typesOf(ShaftCategory category) {
    List<ShaftType> types = new ArrayList<>();
    for (ShaftType type : ShaftType.values()) {
      if (type.category() == category) {
        types.add(type);
      }
    }
    return types;
  }

  /** Gem/ore families in enum order, such as "Topaz", "Jade", "Titanium". */
  public static List<String> gemOreFamilies() {
    List<String> families = new ArrayList<>();
    for (ShaftType type : typesOf(ShaftCategory.GEMSTONE_ORE)) {
      if (!families.contains(type.family())) {
        families.add(type.family());
      }
    }
    return families;
  }

  /** The gem/ore shaft types of one family, in enum order; Jade gives JADE_1 and JADE_2. */
  public static List<ShaftType> typesOfFamily(String family) {
    List<ShaftType> types = new ArrayList<>();
    for (ShaftType type : typesOf(ShaftCategory.GEMSTONE_ORE)) {
      if (type.family().equals(family)) {
        types.add(type);
      }
    }
    if (types.isEmpty()) {
      throw new IllegalArgumentException(family + " is not a gemstone or ore family");
    }
    return types;
  }

  /**
   * The corpse types a player can set a minimum for: only Lapis (Teun 2026-12-12). Umber and
   * Tungsten need a key; whether players want a keyed option is asked in the playtest.
   */
  public static List<CorpseType> minimumCorpseTypes() {
    return List.of(CorpseType.LAPIS);
  }

  /** The ore families: Titanium, Umber and Tungsten. Every other gem/ore family is a gemstone. */
  public static final Set<String> ORES = Set.of("Titanium", "Umber", "Tungsten");

  /**
   * Whether a gem/ore family takes corpse minimums: only gemstones, not ores or Littlefoot's Den.
   */
  public static boolean takesMinimums(String family) {
    typesOfFamily(family);
    return !family.equals(LITTLEFOOTS_DEN) && !ORES.contains(family);
  }

  /**
   * Fills a form from the server's list. Any gem/ore type turns on its whole family. When the
   * server holds different minimums for types of one family (saved before families existed), the
   * highest minimum per corpse type wins, so the player never gets a shaft below what they asked.
   * Minimums the current rules do not allow (keyed or Vanguard corpses, Littlefoot's Den, above the
   * limit) are dropped or clamped by {@link #setMinimum}.
   */
  public static RegistrationForm from(ApiModels.RegistrationList list) {
    RegistrationForm form = new RegistrationForm();
    if (list == null || list.registrations() == null) {
      return form;
    }
    for (ApiModels.Registration r : list.registrations()) {
      if (r == null || r.category() == null || r.shaftTypes() == null) {
        continue;
      }
      for (ShaftType type : r.shaftTypes()) {
        if (type == null || type.category() != r.category()) {
          continue;
        }
        if (!r.pointsOn()) {
          form.pointsOff.add(type.queueKey());
        }
        switch (r.category()) {
          case VANGUARD -> form.vanguard = true;
          case CRYSTAL -> form.crystals.add(type);
          case GEMSTONE_ORE -> {
            String family = type.family();
            form.setWaiting(family, true);
            if (r.minCorpses() != null) {
              r.minCorpses()
                  .forEach(
                      (corpse, count) -> {
                        if (corpse != null && count != null) {
                          form.setMinimum(
                              family, corpse, Math.max(count, form.minimum(family, corpse)));
                        }
                      });
            }
          }
        }
      }
    }
    return form;
  }

  /**
   * The list to send: one Vanguard request, the chosen crystal types in one request (two when "Use
   * points" differs between them), and one request per chosen gem/ore family with all its shaft
   * types and its non-zero minimums. {@code usePoints} is only sent when off.
   */
  public ApiModels.RegistrationList toList() {
    List<ApiModels.Registration> result = new ArrayList<>();
    if (vanguard) {
      result.add(
          new ApiModels.Registration(
              ShaftCategory.VANGUARD,
              List.of(ShaftType.VANGUARD),
              null,
              flag(ShaftType.VANGUARD.queueKey())));
    }
    List<ShaftType> withPoints = new ArrayList<>();
    List<ShaftType> withoutPoints = new ArrayList<>();
    for (ShaftType type : crystals) {
      (usesPoints(type.queueKey()) ? withPoints : withoutPoints).add(type);
    }
    if (!withPoints.isEmpty()) {
      result.add(new ApiModels.Registration(ShaftCategory.CRYSTAL, withPoints, null));
    }
    if (!withoutPoints.isEmpty()) {
      result.add(new ApiModels.Registration(ShaftCategory.CRYSTAL, withoutPoints, null, false));
    }
    gemOre.forEach(
        (family, minimums) -> {
          Map<CorpseType, Integer> nonZero = new LinkedHashMap<>();
          minimums.forEach(
              (corpse, count) -> {
                if (count > 0) {
                  nonZero.put(corpse, count);
                }
              });
          List<ShaftType> types = typesOfFamily(family);
          result.add(
              new ApiModels.Registration(
                  ShaftCategory.GEMSTONE_ORE,
                  types,
                  nonZero.isEmpty() ? null : nonZero,
                  flag(types.get(0).queueKey())));
        });
    return new ApiModels.RegistrationList(result);
  }

  /** Whether the player's points count in this queue, such as {@code JADE}; on by default. */
  public boolean usesPoints(String queueKey) {
    return !pointsOff.contains(queueKey);
  }

  /** Ticks or unticks "Use points" for one queue. Kept when the shaft is turned off and on. */
  public void setUsesPoints(String queueKey, boolean use) {
    if (use) {
      pointsOff.remove(queueKey);
    } else {
      pointsOff.add(queueKey);
    }
  }

  private Boolean flag(String queueKey) {
    return usesPoints(queueKey) ? null : Boolean.FALSE;
  }

  public boolean vanguard() {
    return vanguard;
  }

  public void setVanguard(boolean vanguard) {
    this.vanguard = vanguard;
  }

  public boolean crystal(ShaftType type) {
    return crystals.contains(type);
  }

  public void setCrystal(ShaftType type, boolean waiting) {
    require(type, ShaftCategory.CRYSTAL);
    if (waiting) {
      crystals.add(type);
    } else {
      crystals.remove(type);
    }
  }

  /** Whether the player waits for this gem/ore family, such as "Jade". */
  public boolean waiting(String family) {
    return gemOre.containsKey(family);
  }

  /** Turns waiting for a gem/ore family on or off. Turning it off forgets its minimums. */
  public void setWaiting(String family, boolean waiting) {
    typesOfFamily(family);
    if (waiting) {
      gemOre.computeIfAbsent(family, f -> new EnumMap<>(CorpseType.class));
    } else {
      gemOre.remove(family);
    }
  }

  public int minimum(String family, CorpseType corpse) {
    Map<CorpseType, Integer> minimums = gemOre.get(family);
    return minimums == null ? 0 : minimums.getOrDefault(corpse, 0);
  }

  /**
   * Sets a corpse minimum, clamped to 0..{@link #MAX_MINIMUM}. Has no effect unless the player
   * waits for this family, for any corpse type other than Lapis, or for ores and Littlefoot's Den,
   * so the screen can show controls for every family without registering them.
   */
  public void setMinimum(String family, CorpseType corpse, int count) {
    if (!takesMinimums(family) || !minimumCorpseTypes().contains(corpse)) {
      return;
    }
    Map<CorpseType, Integer> minimums = gemOre.get(family);
    if (minimums != null) {
      minimums.put(corpse, Math.clamp(count, 0, MAX_MINIMUM));
    }
  }

  /**
   * The Lapis minimum at a slider position from 0.0 (left end) to 1.0 (right end), rounded to the
   * nearest whole step: 0 to {@link #MAX_MINIMUM}.
   */
  public static int minimumAt(double position) {
    return (int) Math.round(Math.clamp(position, 0.0, 1.0) * MAX_MINIMUM);
  }

  /** The slider position of a Lapis minimum, the inverse of {@link #minimumAt}. */
  public static double positionOf(int minimum) {
    return Math.clamp(minimum, 0, MAX_MINIMUM) / (double) MAX_MINIMUM;
  }

  /** The slider label, for example "0 Lapis" or "2 Lapis". */
  public static String minimumLabel(int minimum) {
    return Math.clamp(minimum, 0, MAX_MINIMUM) + " " + CorpseType.LAPIS.displayName();
  }

  /** The highest value {@link #setMinimum} would accept for this corpse type right now. */
  public int maxMinimum(String family, CorpseType corpse) {
    if (!takesMinimums(family) || !minimumCorpseTypes().contains(corpse)) {
      return 0;
    }
    return MAX_MINIMUM;
  }

  /**
   * Most queues a player may wait in (balancing, Teun 2026-12-07); the server refuses more.
   * Vanguard, each crystal and each gem/ore family count as one.
   */
  public static final int MAX_QUEUES = 3;

  /** Whether one more shaft can be turned on. */
  public boolean canWaitInMore() {
    return queueCount() < MAX_QUEUES;
  }

  /** Number of queues this form puts the player in, for the save message. */
  public int queueCount() {
    return (vanguard ? 1 : 0) + crystals.size() + gemOre.size();
  }

  private static void require(ShaftType type, ShaftCategory category) {
    if (type.category() != category) {
      throw new IllegalArgumentException(type + " is not a " + category + " shaft");
    }
  }
}

package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the registration screen edits (US-07, US-08): Vanguard on or off, a set of crystal types,
 * and per gem/ore shaft type whether the player waits for it and the corpse minimums. Each gem/ore
 * type has exactly one entry, so the screen can never produce two requests for the same type; to
 * change the minimums the player edits that entry.
 */
public final class RegistrationForm {
  /** Highest minimum the screen offers per corpse type. */
  public static final int MAX_MINIMUM = 5;

  private boolean vanguard;
  private final Set<ShaftType> crystals = EnumSet.noneOf(ShaftType.class);
  private final Map<ShaftType, Map<CorpseType, Integer>> gemOre = new EnumMap<>(ShaftType.class);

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

  /** Fills a form from the server's list. A gem/ore request for several types is split per type. */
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
        switch (r.category()) {
          case VANGUARD -> form.vanguard = true;
          case CRYSTAL -> form.crystals.add(type);
          case GEMSTONE_ORE -> {
            form.setWaiting(type, true);
            if (r.minCorpses() != null) {
              r.minCorpses()
                  .forEach(
                      (corpse, count) -> {
                        if (corpse != null && count != null) {
                          form.setMinimum(type, corpse, count);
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
   * The list to send: one Vanguard request, one Crystal request with all chosen crystal types, and
   * one request per chosen gem/ore type with its non-zero minimums.
   */
  public ApiModels.RegistrationList toList() {
    List<ApiModels.Registration> result = new ArrayList<>();
    if (vanguard) {
      result.add(
          new ApiModels.Registration(ShaftCategory.VANGUARD, List.of(ShaftType.VANGUARD), null));
    }
    if (!crystals.isEmpty()) {
      result.add(new ApiModels.Registration(ShaftCategory.CRYSTAL, List.copyOf(crystals), null));
    }
    gemOre.forEach(
        (type, minimums) -> {
          Map<CorpseType, Integer> nonZero = new LinkedHashMap<>();
          minimums.forEach(
              (corpse, count) -> {
                if (count > 0) {
                  nonZero.put(corpse, count);
                }
              });
          result.add(
              new ApiModels.Registration(
                  ShaftCategory.GEMSTONE_ORE, List.of(type), nonZero.isEmpty() ? null : nonZero));
        });
    return new ApiModels.RegistrationList(result);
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

  public boolean waiting(ShaftType type) {
    return gemOre.containsKey(type);
  }

  /** Turns waiting for a gem/ore type on or off. Turning it off forgets its minimums. */
  public void setWaiting(ShaftType type, boolean waiting) {
    require(type, ShaftCategory.GEMSTONE_ORE);
    if (waiting) {
      gemOre.computeIfAbsent(type, t -> new EnumMap<>(CorpseType.class));
    } else {
      gemOre.remove(type);
    }
  }

  public int minimum(ShaftType type, CorpseType corpse) {
    Map<CorpseType, Integer> minimums = gemOre.get(type);
    return minimums == null ? 0 : minimums.getOrDefault(corpse, 0);
  }

  /**
   * Sets a corpse minimum, clamped to 0..{@link #MAX_MINIMUM}. Has no effect unless the player
   * waits for this type, so the screen can show sliders for every type without registering them.
   */
  public void setMinimum(ShaftType type, CorpseType corpse, int count) {
    require(type, ShaftCategory.GEMSTONE_ORE);
    Map<CorpseType, Integer> minimums = gemOre.get(type);
    if (minimums != null) {
      minimums.put(corpse, Math.clamp(count, 0, MAX_MINIMUM));
    }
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

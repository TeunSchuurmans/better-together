package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.ArrayList;
import java.util.List;

/**
 * One row of the shaft list on the Better Together screen: a shaft the player can wait for, in the
 * section the screen shows it under. Crystal shafts and Vanguard are one shaft type each; gemstone
 * and ore rows are a whole family (Jade covers Jade 1 and Jade 2).
 */
public record ShaftChoice(Section section, String name, ShaftType type, String family) {
  /** The headed sections of the list, in screen order. */
  public enum Section {
    CRYSTAL("Crystal shafts"),
    GEMSTONE("Gemstone shafts"),
    ORE("Ore shafts"),
    MISC("Misc shafts");

    private final String title;

    Section(String title) {
      this.title = title;
    }

    public String title() {
      return title;
    }
  }

  /** Every row of the list, grouped by section in screen order. */
  public static List<ShaftChoice> all() {
    List<ShaftChoice> crystals = new ArrayList<>();
    for (ShaftType type : RegistrationForm.typesOf(ShaftCategory.CRYSTAL)) {
      crystals.add(new ShaftChoice(Section.CRYSTAL, type.displayName(), type, null));
    }
    List<ShaftChoice> gems = new ArrayList<>();
    List<ShaftChoice> ores = new ArrayList<>();
    List<ShaftChoice> misc = new ArrayList<>();
    misc.add(new ShaftChoice(Section.MISC, "Vanguard", ShaftType.VANGUARD, null));
    for (String family : RegistrationForm.gemOreFamilies()) {
      if (family.equals(ShaftType.LITTLEFOOTS_DEN.family())) {
        misc.add(new ShaftChoice(Section.MISC, family, null, family));
      } else if (RegistrationForm.ORES.contains(family)) {
        ores.add(new ShaftChoice(Section.ORE, family, null, family));
      } else {
        gems.add(new ShaftChoice(Section.GEMSTONE, family, null, family));
      }
    }
    List<ShaftChoice> all = new ArrayList<>(crystals);
    all.addAll(gems);
    all.addAll(ores);
    all.addAll(misc);
    return all;
  }

  /**
   * Whether this row is a gem/ore family, so it takes corpse minimums (except Littlefoot's Den).
   */
  public boolean isGemOre() {
    return family != null;
  }

  /** Whether the row offers corpse minimums. */
  public boolean takesMinimums() {
    return isGemOre() && RegistrationForm.takesMinimums(family);
  }

  /** The server's queue for this row, for example {@code ONYX} or {@code RUBY_CRYSTAL}. */
  public String queueKey() {
    return isGemOre() ? RegistrationForm.typesOfFamily(family).get(0).queueKey() : type.queueKey();
  }

  /** Whether the form waits for this shaft. */
  public boolean waiting(RegistrationForm form) {
    if (isGemOre()) {
      return form.waiting(family);
    }
    return type == ShaftType.VANGUARD ? form.vanguard() : form.crystal(type);
  }

  /** Whether "Use points" is ticked for this shaft's queue. */
  public boolean usesPoints(RegistrationForm form) {
    return form.usesPoints(queueKey());
  }

  public void setUsesPoints(RegistrationForm form, boolean use) {
    form.setUsesPoints(queueKey(), use);
  }

  /** Turns waiting for this shaft on or off in the form. */
  public void setWaiting(RegistrationForm form, boolean waiting) {
    if (isGemOre()) {
      form.setWaiting(family, waiting);
    } else if (type == ShaftType.VANGUARD) {
      form.setVanguard(waiting);
    } else {
      form.setCrystal(type, waiting);
    }
  }
}

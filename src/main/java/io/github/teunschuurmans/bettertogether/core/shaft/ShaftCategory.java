package io.github.teunschuurmans.bettertogether.core.shaft;

/**
 * The three kinds of shaft. The category decides what a waiter can ask for and how many players a
 * finder may invite.
 */
public enum ShaftCategory {
  /** Vanguard shafts. The finder may invite up to 3 players. */
  VANGUARD("Vanguard", 3),
  /** Crystal variants. The finder may invite up to 3 players. */
  CRYSTAL("crystal", 3),
  /**
   * Gem 1 and 2 variants and the ore shafts. The finder invites 1 player, who mines alone so their
   * rates stay up. Waiters can ask for a minimum number of corpses per type.
   */
  GEMSTONE_ORE("gem/ore", 1);

  private final String label;
  private final int maxInvites;

  ShaftCategory(String label, int maxInvites) {
    this.label = label;
    this.maxInvites = maxInvites;
  }

  /** The short label shown in the HUD, for example {@code gem/ore}. */
  public String label() {
    return label;
  }

  /** How many players a finder may invite into a shaft of this category. */
  public int maxInvites() {
    return maxInvites;
  }
}

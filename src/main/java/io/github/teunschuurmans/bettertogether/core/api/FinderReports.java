package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Decides what the finder's mod tells the live queue about the shaft the player is in (US-10): a
 * {@code sighting} on entering and whenever a corpse count goes up, {@code left_shaft} on leaving.
 * Only what the sidebar and tab list already show; nothing is sent to Hypixel.
 */
public final class FinderReports {
  private ShaftType shaft;
  private String server;
  private Map<CorpseType, Integer> sent = Map.of();

  /**
   * The messages for the latest read of the sidebar and tab list, in order; often none.
   *
   * @param current the shaft the player is in, if any
   * @param serverId the Hypixel server id from the sidebar, if read
   * @param corpses the corpses in the tab list
   */
  public List<Object> update(
      Optional<ShaftType> current, Optional<String> serverId, List<Corpse> corpses) {
    if (current.isPresent() && serverId.isEmpty()) {
      // The sidebar line can be missing for a read; wait for it, or keep the server already seen.
      if (shaft == null) {
        return List.of();
      }
      serverId = Optional.of(server);
    }
    if (current.isEmpty()) {
      if (shaft == null) {
        return List.of();
      }
      shaft = null;
      server = null;
      sent = Map.of();
      return List.of(new WsModels.LeftShaft());
    }
    Map<CorpseType, Integer> counts = count(corpses);
    if (current.get() != shaft || !serverId.get().equals(server)) {
      boolean wasIn = shaft != null;
      shaft = current.get();
      server = serverId.get();
      sent = counts;
      WsModels.Sighting sighting = new WsModels.Sighting(shaft, server, counts);
      return wasIn ? List.of(new WsModels.LeftShaft(), sighting) : List.of(sighting);
    }
    if (!goesUp(counts)) {
      return List.of();
    }
    sent = counts;
    return List.of(new WsModels.Sighting(shaft, server, counts));
  }

  /** The sighting to send again after the live queue reconnects, or null outside a shaft. */
  public WsModels.Sighting current() {
    return shaft == null ? null : new WsModels.Sighting(shaft, server, sent);
  }

  private boolean goesUp(Map<CorpseType, Integer> counts) {
    for (Map.Entry<CorpseType, Integer> entry : counts.entrySet()) {
      if (entry.getValue() > sent.getOrDefault(entry.getKey(), 0)) {
        return true;
      }
    }
    return false;
  }

  /** Corpses per type, looted or not: the server keeps the highest count it heard. */
  static Map<CorpseType, Integer> count(List<Corpse> corpses) {
    Map<CorpseType, Integer> counts = new EnumMap<>(CorpseType.class);
    for (Corpse corpse : corpses) {
      counts.merge(corpse.type(), 1, Integer::sum);
    }
    return Map.copyOf(counts);
  }
}

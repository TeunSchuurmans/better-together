package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseCounter;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ScoreboardShaftParser;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker.Change;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the sidebar a few times a second, feeds the shaft tracker, and counts corpses while the
 * player is in a shaft. Read-only: it never sends chat, commands or packets.
 */
final class ShaftDetector {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  /** Ticks between sidebar reads: 5 ticks is four reads a second. */
  private static final int READ_INTERVAL_TICKS = 5;

  private final ShaftTracker tracker = new ShaftTracker();
  private final CorpseCounter corpses = new CorpseCounter();
  private int ticks;

  ShaftTracker tracker() {
    return tracker;
  }

  CorpseCounter corpses() {
    return corpses;
  }

  void onEndTick(Minecraft client) {
    if (++ticks < READ_INTERVAL_TICKS) {
      return;
    }
    ticks = 0;
    Optional<String> code = ScoreboardShaftParser.findCode(SidebarReader.read(client));
    for (Change change : tracker.update(code)) {
      switch (change) {
        case Change.Entered entered -> {
          corpses.reset();
          LOGGER.info("Entered {} mineshaft", entered.type().displayName());
        }
        case Change.Left left -> {
          corpses.reset();
          LOGGER.info("Left {} mineshaft", left.type().displayName());
        }
        case Change.UnknownCode unknown ->
            LOGGER.warn("Unknown mineshaft code '{}'; please report it", unknown.code());
      }
    }
    if (tracker.current().isPresent()) {
      CorpseScanner.forEachHelmet(
          client,
          (stand, helmetId) ->
              CorpseType.fromHelmetId(helmetId)
                  .ifPresent(type -> corpses.record(stand.getUUID(), type)));
    }
  }
}

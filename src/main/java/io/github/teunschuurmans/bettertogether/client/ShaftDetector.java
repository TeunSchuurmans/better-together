package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.ScoreboardShaftParser;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftTracker.Change;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import io.github.teunschuurmans.bettertogether.core.shaft.TabListCorpseParser;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the sidebar and tab list a few times a second, feeds the shaft tracker, and keeps the
 * shaft's corpse list. Read-only: it never sends chat, commands or packets to Minecraft.
 */
final class ShaftDetector {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  /** Ticks between reads: 5 ticks is four reads a second. */
  private static final int READ_INTERVAL_TICKS = 5;

  /** Reads in a shaft without a server id before warning: 20 reads is five seconds. */
  private static final int NO_SERVER_READS_BEFORE_WARNING = 20;

  /** Gets every read, for the live queue's sighting reports. */
  interface Reader {
    void read(Optional<ShaftType> current, Optional<String> server, List<Corpse> corpses);
  }

  private final ShaftTracker tracker = new ShaftTracker();
  private final Reader reader;
  private List<Corpse> corpses = List.of();
  private int ticks;
  private int noServerReads;

  ShaftDetector(Reader reader) {
    this.reader = reader;
  }

  ShaftTracker tracker() {
    return tracker;
  }

  /** The corpses of the current shaft, empty when not in a shaft. */
  List<Corpse> corpses() {
    return corpses;
  }

  void onEndTick(Minecraft client) {
    if (++ticks < READ_INTERVAL_TICKS) {
      return;
    }
    ticks = 0;
    List<String> sidebar = SidebarReader.read(client);
    Optional<String> code = ScoreboardShaftParser.findCode(sidebar);
    for (Change change : tracker.update(code)) {
      switch (change) {
        case Change.Entered entered ->
            LOGGER.info("Entered {} mineshaft", entered.type().displayName());
        case Change.Left left -> LOGGER.info("Left {} mineshaft", left.type().displayName());
        case Change.UnknownCode unknown ->
            LOGGER.warn("Unknown mineshaft code '{}'; please report it", unknown.code());
      }
    }
    corpses =
        tracker.current().isPresent()
            ? TabListCorpseParser.parse(TabListReader.read(client))
            : List.of();
    Optional<String> server = ScoreboardShaftParser.findServer(sidebar);
    if (tracker.current().isPresent() && server.isEmpty()) {
      // Without the server id the shaft can't be reported; say so once instead of failing quietly.
      if (++noServerReads == NO_SERVER_READS_BEFORE_WARNING) {
        LOGGER.warn("Can't read the Hypixel server id from the sidebar; please report /bt dump");
      }
    } else {
      noServerReads = 0;
    }
    reader.read(tracker.current(), server, corpses);
  }
}

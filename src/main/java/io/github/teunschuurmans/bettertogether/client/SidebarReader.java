package io.github.teunschuurmans.bettertogether.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Reads the sidebar scoreboard lines exactly as the player sees them, top to bottom. */
final class SidebarReader {
  private SidebarReader() {}

  /** The visible sidebar lines, or an empty list when there is no level or no sidebar. */
  static List<String> read(Minecraft client) {
    if (client.level == null) {
      return List.of();
    }
    Scoreboard scoreboard = client.level.getScoreboard();
    Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
    if (objective == null) {
      return List.of();
    }
    List<String> lines = new ArrayList<>();
    lines.add(objective.getDisplayName().getString());
    scoreboard.listPlayerScores(objective).stream()
        .filter(entry -> !entry.isHidden())
        .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed())
        .forEach(
            entry -> {
              PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
              lines.add(PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString());
            });
    return List.copyOf(lines);
  }
}

package io.github.teunschuurmans.bettertogether.client;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;

/**
 * Reads the tab list lines in the order the player sees them: by team name, then by profile name,
 * which is how Hypixel orders its tab list columns.
 */
final class TabListReader {
  private static final Comparator<PlayerInfo> ORDER =
      Comparator.comparing(TabListReader::teamName)
          .thenComparing(info -> info.getProfile().name(), String::compareToIgnoreCase);

  private TabListReader() {}

  /** The tab list lines, or an empty list when not connected. */
  static List<String> read(Minecraft client) {
    ClientPacketListener connection = client.getConnection();
    if (connection == null) {
      return List.of();
    }
    return connection.getListedOnlinePlayers().stream()
        .sorted(ORDER)
        .map(TabListReader::text)
        .toList();
  }

  private static String teamName(PlayerInfo info) {
    PlayerTeam team = info.getTeam();
    return team == null ? "" : team.getName();
  }

  private static String text(PlayerInfo info) {
    Component name = info.getTabListDisplayName();
    return name == null ? info.getProfile().name() : name.getString();
  }
}

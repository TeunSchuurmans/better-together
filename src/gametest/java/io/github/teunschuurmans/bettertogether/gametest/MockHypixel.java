package io.github.teunschuurmans.bettertogether.gametest;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

/**
 * The mock Hypixel server: shows Hypixel-style sidebar and tab list lines to the test client, the
 * only two things the mod reads to detect a mineshaft (US-01, US-25). Test-only.
 */
final class MockHypixel {
  private static final String OBJECTIVE = "bt_mock";

  private final TestServerContext server;
  private final List<UUID> tabEntries = new ArrayList<>();

  MockHypixel(TestServerContext server) {
    this.server = server;
  }

  /**
   * Shows a sidebar: the first line is the title (for example {@code SKYBLOCK}), the others are
   * shown top to bottom like Hypixel's scoreboard. Replaces any earlier sidebar.
   */
  void showSidebar(List<String> lines) {
    clearSidebar();
    server.runCommand(
        "scoreboard objectives add %s dummy \"%s\"".formatted(OBJECTIVE, lines.getFirst()));
    server.runCommand("scoreboard objectives setdisplay sidebar " + OBJECTIVE);
    List<String> body = lines.subList(1, lines.size());
    server.runOnServer(
        s -> {
          Scoreboard scoreboard = s.getScoreboard();
          Objective objective = scoreboard.getObjective(OBJECTIVE);
          for (int i = 0; i < body.size(); i++) {
            // Hypixel scores count down from the top; blank lines need unique invisible names.
            String line = body.get(i).isEmpty() ? " ".repeat(i + 1) : body.get(i);
            scoreboard
                .getOrCreatePlayerScore(ScoreHolder.forNameOnly(line), objective)
                .set(body.size() - i);
          }
        });
  }

  /** Removes the sidebar, as outside SkyBlock. */
  void clearSidebar() {
    server.runOnServer(
        s -> {
          Scoreboard scoreboard = s.getScoreboard();
          Objective objective = scoreboard.getObjective(OBJECTIVE);
          if (objective != null) {
            scoreboard.removeObjective(objective);
          }
        });
  }

  /**
   * Shows tab list lines the way Hypixel does: one fake, listed entry per line with the text as its
   * display name, named so they sort in the given order. Replaces any earlier mock lines.
   */
  void showTabList(List<String> lines) {
    clearTabList();
    server.runOnServer(
        s -> {
          ServerLevel level = s.overworld();
          List<ServerPlayer> entries = new ArrayList<>();
          for (int i = 0; i < lines.size(); i++) {
            String name = "~bt%03d".formatted(i);
            UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
            entries.add(new TabLine(level, new GameProfile(id, name), lines.get(i)));
            tabEntries.add(id);
          }
          s.getPlayerList()
              .broadcastAll(
                  new ClientboundPlayerInfoUpdatePacket(
                      EnumSet.of(
                          ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                          ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED,
                          ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME),
                      entries));
        });
  }

  /** Removes the mock tab list lines. */
  void clearTabList() {
    if (tabEntries.isEmpty()) {
      return;
    }
    List<UUID> ids = List.copyOf(tabEntries);
    tabEntries.clear();
    server.runOnServer(
        s -> s.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(ids)));
  }

  /** A tab list line: a fake player that only exists to carry a display name. */
  private static final class TabLine extends FakePlayer {
    private final Component text;

    TabLine(ServerLevel level, GameProfile profile, String text) {
      super(level, profile);
      this.text = Component.literal(text);
    }

    @Override
    public Component getTabListDisplayName() {
      return text;
    }
  }
}

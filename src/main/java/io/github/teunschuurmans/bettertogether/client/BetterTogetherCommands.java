package io.github.teunschuurmans.bettertogether.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.api.ServerAddress;
import io.github.teunschuurmans.bettertogether.core.shaft.DumpReport;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client-side {@code /bettertogether} commands, also reachable as {@code /bt}. They run on the
 * player's own client and print to their own chat only; nothing is sent to the Minecraft server.
 * {@code login} talks to the Better Together API; {@code pause} to the live queue.
 */
final class BetterTogetherCommands {
  private static final int DUMP_COLOR = 0xAAAAAA;

  private BetterTogetherCommands() {}

  /** The full command name and its short alias; both run the same commands. */
  static final List<String> NAMES = List.of(BetterTogetherClient.MOD_ID, "bt");

  static void register(
      CommandDispatcher<FabricClientCommandSource> dispatcher,
      ShaftDetector detector,
      ModConfig config,
      ApiService api) {
    for (String name : NAMES) {
      dispatcher.register(tree(name, detector, config, api));
    }
  }

  private static LiteralArgumentBuilder<FabricClientCommandSource> tree(
      String name, ShaftDetector detector, ModConfig config, ApiService api) {
    return ClientCommands.literal(name)
        .executes(
            context -> {
              api.openScreen();
              return 1;
            })
        .then(
            ClientCommands.literal("login")
                .executes(
                    context -> {
                      context
                          .getSource()
                          .sendFeedback(
                              Chat.component(ChatLine.info().text("Logging in...").build()));
                      api.loginAndLoad()
                          .thenRun(
                              () ->
                                  api.tell(
                                      ChatLine.success()
                                          .text("Logged in as ")
                                          .value(api.api().player().name())
                                          .build()));
                      return 1;
                    }))
        .then(
            ClientCommands.literal("status")
                .executes(
                    context -> {
                      context.getSource().sendFeedback(Chat.component(statusLine(api)));
                      return 1;
                    }))
        .then(
            ClientCommands.literal("dump")
                .executes(
                    context -> {
                      Minecraft client = context.getSource().getClient();
                      List<String> lines =
                          DumpReport.lines(
                              SidebarReader.read(client),
                              detector.tracker().current(),
                              TabListReader.read(client));
                      FabricClientCommandSource source = context.getSource();
                      source.sendFeedback(
                          Chat.component(ChatLine.info().text(lines.getFirst()).build()));
                      lines.stream()
                          .skip(1)
                          .forEach(
                              line ->
                                  source.sendFeedback(
                                      Component.literal(line).withColor(DUMP_COLOR)));
                      return 1;
                    }))
        .then(
            ClientCommands.literal("pause")
                .executes(
                    context -> {
                      context.getSource().sendFeedback(Chat.component(pauseLine(api)));
                      return 1;
                    }))
        .then(
            ClientCommands.literal("gui")
                .executes(
                    context -> {
                      NextTickScreen.open(
                          parent -> new HudEditorScreen(null, config, api.waiting()));
                      return 1;
                    }))
        .then(
            ClientCommands.literal("hud")
                .then(ClientCommands.literal("on").executes(context -> setHud(config, true)))
                .then(ClientCommands.literal("off").executes(context -> setHud(config, false))));
  }

  static ChatLine statusLine(ApiService api) {
    var player = api.api().player();
    String state = api.status().state().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    ChatLine.Builder line = ChatLine.info().text("Status: ").value(state);
    if (player == null) {
      line.text(", not logged in");
    } else {
      line.text(", logged in as ").value(player.name());
    }
    if (api.live()) {
      line.text(", live queue ").value(api.paused() ? "paused" : "on");
    }
    if (ServerAddress.overridden()) {
      line.text(" (custom server " + api.serverUrl() + ")");
    }
    String message = api.status().message();
    if (!message.isEmpty()) {
      line.text(". " + message);
    }
    return line.build();
  }

  /** Asks the server to flip pause; the HUD shows the new status when the server confirms it. */
  static ChatLine pauseLine(ApiService api) {
    boolean pausing = !api.paused();
    if (!api.togglePause()) {
      return ChatLine.error().text("Not connected to the live queue yet.").build();
    }
    return pausing
        ? ChatLine.info()
            .text("Pausing your queues: no invites and your waiting time stops. ")
            .value("/bt pause")
            .text(" again to come back.")
            .build()
        : ChatLine.success().text("Back in your queues.").build();
  }

  // The HUD switch changes the setting silently: the HUD itself shows the result.
  private static int setHud(ModConfig config, boolean enabled) {
    config.hudEnabled = enabled;
    config.save();
    return 1;
  }
}

package io.github.teunschuurmans.bettertogether.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.shaft.DumpReport;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client-side {@code /bettertogether} commands. They run on the player's own client and print to
 * their own chat only; nothing is sent to the Minecraft server. {@code login} talks to the Better
 * Together API.
 */
final class BetterTogetherCommands {
  private BetterTogetherCommands() {}

  static void register(
      CommandDispatcher<FabricClientCommandSource> dispatcher,
      ShaftDetector detector,
      ModConfig config,
      ApiService api) {
    dispatcher.register(
        ClientCommands.literal(BetterTogetherClient.MOD_ID)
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
                              .sendFeedback(Component.literal("Logging in to Better Together..."));
                          api.loginAndLoad()
                              .thenRun(
                                  () ->
                                      api.tell(
                                          "Logged in to Better Together as "
                                              + api.api().player().name(),
                                          ApiService.GREEN));
                          return 1;
                        }))
            .then(
                ClientCommands.literal("status")
                    .executes(
                        context -> {
                          context
                              .getSource()
                              .sendFeedback(Component.literal(statusLine(api, config)));
                          return 1;
                        }))
            .then(
                ClientCommands.literal("dump")
                    .executes(
                        context -> {
                          Minecraft client = context.getSource().getClient();
                          DumpReport.lines(
                                  SidebarReader.read(client),
                                  detector.tracker().current(),
                                  TabListReader.read(client))
                              .forEach(
                                  line ->
                                      context.getSource().sendFeedback(Component.literal(line)));
                          return 1;
                        }))
            .then(
                ClientCommands.literal("hud")
                    .then(
                        ClientCommands.literal("on")
                            .executes(context -> setHud(context.getSource(), config, true)))
                    .then(
                        ClientCommands.literal("move")
                            .then(
                                ClientCommands.argument("x", IntegerArgumentType.integer(0))
                                    .then(
                                        ClientCommands.argument("y", IntegerArgumentType.integer(0))
                                            .executes(
                                                context ->
                                                    moveHud(
                                                        context.getSource(),
                                                        config,
                                                        IntegerArgumentType.getInteger(
                                                            context, "x"),
                                                        IntegerArgumentType.getInteger(
                                                            context, "y"))))))
                    .then(
                        ClientCommands.literal("off")
                            .executes(context -> setHud(context.getSource(), config, false)))));
  }

  static String statusLine(ApiService api, ModConfig config) {
    var player = api.api().player();
    String who = player == null ? "not logged in" : "logged in as " + player.name();
    String message = api.status().message();
    return "Better Together: "
        + api.status().state().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ')
        + ", "
        + who
        + " ("
        + config.serverUrl
        + ")"
        + (message.isEmpty() ? "" : ". " + message);
  }

  private static int moveHud(FabricClientCommandSource source, ModConfig config, int x, int y) {
    config.hudX = x;
    config.hudY = y;
    config.save();
    source.sendFeedback(Component.literal("Better Together queue HUD moved to " + x + ", " + y));
    return 1;
  }

  private static int setHud(FabricClientCommandSource source, ModConfig config, boolean enabled) {
    config.hudEnabled = enabled;
    config.save();
    source.sendFeedback(Component.literal("Better Together queue HUD " + (enabled ? "on" : "off")));
    return 1;
  }
}

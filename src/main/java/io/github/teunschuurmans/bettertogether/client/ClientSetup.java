package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Wires shaft detection, the HUD line, the API login and the client commands into the game. */
public final class ClientSetup {
  private static ApiService api;

  private ClientSetup() {}

  /** The running API service, for entry points Fabric creates itself (Mod Menu). */
  static ApiService api() {
    return api;
  }

  /** Registers every listener. Called once from the client entry point. */
  public static void register() {
    ModConfig config = ModConfig.load();
    api = new ApiService(Minecraft.getInstance(), config);
    ShaftDetector detector = new ShaftDetector(api::onShaftRead);
    OpenScreenKey openKey = new OpenScreenKey(api);

    ClientTickEvents.END_CLIENT_TICK.register(detector::onEndTick);
    ClientTickEvents.END_CLIENT_TICK.register(openKey::onEndTick);
    ClientTickEvents.END_CLIENT_TICK.register(NextTickScreen::onEndTick);
    ClientTickEvents.END_CLIENT_TICK.register(api::onEndTick);
    ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> api.onJoinServer());
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> api.onDisconnect());
    // Read-only: the player's own commands and Hypixel's lines, to notice an invite they sent.
    ClientSendMessageEvents.COMMAND.register(api::onCommand);
    ClientReceiveMessageEvents.GAME.register(
        (message, overlay) -> {
          if (!overlay) {
            api.onGameMessage(message.getString());
          }
        });
    HudElementRegistry.attachElementBefore(
        VanillaHudElements.CHAT,
        Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "queue"),
        new QueueHudElement(api, config)::extract);
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, buildContext) ->
            BetterTogetherCommands.register(dispatcher, detector, config, api));
  }
}

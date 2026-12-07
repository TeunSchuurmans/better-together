package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
    ShaftDetector detector = new ShaftDetector();
    ShaftHudElement hud = new ShaftHudElement(detector, config);
    api = new ApiService(Minecraft.getInstance(), config);
    OpenScreenKey openKey = new OpenScreenKey(api);

    ClientTickEvents.END_CLIENT_TICK.register(detector::onEndTick);
    ClientTickEvents.END_CLIENT_TICK.register(openKey::onEndTick);
    ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> api.onJoinServer());
    HudElementRegistry.attachElementBefore(
        VanillaHudElements.CHAT,
        Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "shaft"),
        hud::extract);
    HudElementRegistry.attachElementBefore(
        VanillaHudElements.CHAT,
        Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "status"),
        new StatusHudElement(api, config)::extract);
    HudElementRegistry.attachElementBefore(
        VanillaHudElements.CHAT,
        Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "queue"),
        new QueueHudElement(api, config)::extract);
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, buildContext) ->
            BetterTogetherCommands.register(dispatcher, detector, config, api));
  }
}

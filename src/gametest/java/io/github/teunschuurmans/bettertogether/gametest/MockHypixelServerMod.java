package io.github.teunschuurmans.bettertogether.gametest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Server side of the mock Hypixel: registers the party commands on the test server. */
public final class MockHypixelServerMod implements ModInitializer {
  @Override
  public void onInitialize() {
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, buildContext, selection) -> MockParty.register(dispatcher));
    ServerTickEvents.END_SERVER_TICK.register(MockParty::onTick);
  }
}

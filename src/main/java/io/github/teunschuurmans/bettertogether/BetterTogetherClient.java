package io.github.teunschuurmans.bettertogether;

import io.github.teunschuurmans.bettertogether.client.ClientSetup;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entry point. Minecraft-specific glue lives here; game rules live in {@code core}. */
public final class BetterTogetherClient implements ClientModInitializer {
  public static final String MOD_ID = "bettertogether";

  private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitializeClient() {
    ClientSetup.register();
    LOGGER.info("Better Together loaded");
  }
}

package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** A key (unbound by default) that opens the Better Together screen (US-08). */
final class OpenScreenKey {
  /** GLFW's "unknown key": the player picks a key under Controls. */
  private static final int UNBOUND = -1;

  private final KeyMapping key;
  private final ApiService api;

  OpenScreenKey(ApiService api) {
    this.api = api;
    this.key =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.bettertogether.open",
                InputConstants.Type.KEYBOARD,
                UNBOUND,
                KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "main"))));
  }

  void onEndTick(Minecraft client) {
    while (key.consumeClick()) {
      api.openScreen();
    }
  }
}

package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * A key (J by default, changeable under Controls) that opens the Better Together screen (US-08).
 *
 * <p>Not unbound: a key code of -1 with the keyboard type made Minecraft 26.3 read past its key
 * state buffer when it updates all keys (IndexOutOfBoundsException in InputConstants.isKeyDown).
 */
final class OpenScreenKey {
  private final KeyMapping key;
  private final ApiService api;

  OpenScreenKey(ApiService api) {
    this.api = api;
    this.key =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.bettertogether.open",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_J,
                KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "main"))));
  }

  void onEndTick(Minecraft client) {
    while (key.consumeClick()) {
      api.openScreen();
    }
  }
}

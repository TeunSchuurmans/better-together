package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** A key (unbound by default) that opens the Better Together screen (US-08). */
final class OpenScreenKey {
  private final KeyMapping key;
  private final ApiService api;

  OpenScreenKey(ApiService api) {
    this.api = api;
    this.key =
        KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "key.bettertogether.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "main"))));
  }

  void onEndTick(Minecraft client) {
    while (key.consumeClick()) {
      api.openScreen();
    }
  }
}

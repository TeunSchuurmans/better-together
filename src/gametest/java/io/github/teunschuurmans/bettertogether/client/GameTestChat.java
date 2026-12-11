package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import net.minecraft.client.Minecraft;

/**
 * Test-only door to the mod's chat lines, so game tests show a line exactly as the mod does
 * (prefix, colours, click events). Lives in the game test source set, never in the mod jar.
 */
public final class GameTestChat {
  private GameTestChat() {}

  /** Shows the line in the player's own chat, like the mod's {@code tell}. */
  public static void show(Minecraft client, ChatLine line) {
    Chat.show(client, line);
  }
}

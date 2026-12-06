package io.github.teunschuurmans.bettertogether.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Draws Better Together's short status messages ("offline", "saved", ...) for a few seconds, just
 * below the shaft HUD line, on the player's own screen only.
 */
final class StatusHudElement {
  private static final int OFFSET_Y = 30;

  private final ApiService api;
  private final ModConfig config;

  StatusHudElement(ApiService api, ModConfig config) {
    this.api = api;
    this.config = config;
  }

  void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    ApiService.Notice notice = api.notice();
    if (notice == null) {
      return;
    }
    graphics.text(
        Minecraft.getInstance().font,
        notice.text(),
        config.hudX,
        config.hudY + OFFSET_Y,
        notice.color());
  }
}

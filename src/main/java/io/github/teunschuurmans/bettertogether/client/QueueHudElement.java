package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.CommonColors;

/**
 * Draws a block per shaft the player waits for (name and corpse minimums, queue position, status),
 * stacked on a dark panel. Shown while the player waits for something, in and outside shafts,
 * unless they turned the HUD off in the settings or with {@code /bettertogether hud off}.
 */
final class QueueHudElement {
  private static final int LINE_HEIGHT = 10;
  private static final int BLOCK_GAP = 4;
  private static final int PADDING = 3;
  private static final int BACKGROUND = 0x80000000;
  private static final int GRAY = 0xFFAAAAAA;

  private final ApiService api;
  private final ModConfig config;

  QueueHudElement(ApiService api, ModConfig config) {
    this.api = api;
    this.config = config;
  }

  void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    List<QueueHud.Waiting> waiting = api.waiting();
    if (!config.hudEnabled || waiting.isEmpty()) {
      return;
    }
    Font font = Minecraft.getInstance().font;
    int width = 0;
    for (QueueHud.Waiting block : waiting) {
      for (String line : block.lines()) {
        width = Math.max(width, font.width(line));
      }
    }
    int lines = waiting.size() * 3;
    int height = lines * LINE_HEIGHT + (waiting.size() - 1) * BLOCK_GAP;
    int x = config.hudX;
    int y = config.hudY;
    graphics.fill(x, y, x + width + PADDING * 2, y + height + PADDING * 2 - 1, BACKGROUND);
    int lineY = y + PADDING;
    for (QueueHud.Waiting block : waiting) {
      List<String> blockLines = block.lines();
      int partX = x + PADDING;
      for (QueueHud.Part part : block.title()) {
        graphics.text(font, part.text(), partX, lineY, 0xFF000000 | part.color());
        partX += font.width(part.text());
      }
      lineY += LINE_HEIGHT;
      for (int i = 1; i < blockLines.size(); i++) {
        graphics.text(
            font, blockLines.get(i), x + PADDING, lineY, i == 1 ? CommonColors.WHITE : GRAY);
        lineY += LINE_HEIGHT;
      }
      lineY += BLOCK_GAP;
    }
  }
}

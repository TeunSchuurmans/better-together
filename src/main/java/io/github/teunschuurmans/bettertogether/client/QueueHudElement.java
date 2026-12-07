package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.hud.HudPosition;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.CommonColors;

/**
 * Draws a block per shaft the player waits for (name and corpse minimums, queue position, status),
 * stacked on a dark panel. Shown while the player waits for something, in and outside shafts,
 * unless they turned the HUD off in the settings or with {@code /bt hud off}. Players move and
 * resize it with the HUD editor ({@code /bt gui}).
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
    Minecraft client = Minecraft.getInstance();
    HudPosition position = config.hudPosition();
    HudPosition.Point at =
        place(
            client.font,
            waiting,
            position,
            client.getWindow().getGuiScaledWidth(),
            client.getWindow().getGuiScaledHeight());
    draw(graphics, client.font, waiting, at.x(), at.y(), position.scale());
  }

  /** Width of the panel in GUI pixels, before scaling. */
  static int width(Font font, List<QueueHud.Waiting> waiting) {
    int width = 0;
    for (QueueHud.Waiting block : waiting) {
      for (String line : block.lines()) {
        width = Math.max(width, font.width(line));
      }
    }
    return width + PADDING * 2;
  }

  /** Height of the panel in GUI pixels, before scaling. */
  static int height(List<QueueHud.Waiting> waiting) {
    int lines = waiting.size() * 3;
    return lines * LINE_HEIGHT + (waiting.size() - 1) * BLOCK_GAP + PADDING * 2 - 1;
  }

  /** Where the panel's top-left pixel goes on a screen of the given size. */
  static HudPosition.Point place(
      Font font,
      List<QueueHud.Waiting> waiting,
      HudPosition position,
      int screenWidth,
      int screenHeight) {
    return position.place(
        screenWidth,
        screenHeight,
        Math.round(width(font, waiting) * position.scale()),
        Math.round(height(waiting) * position.scale()));
  }

  /** Draws the panel with its top-left pixel at {@code x}, {@code y}, scaled by {@code scale}. */
  static void draw(
      GuiGraphicsExtractor graphics,
      Font font,
      List<QueueHud.Waiting> waiting,
      int x,
      int y,
      float scale) {
    graphics.pose().pushMatrix();
    graphics.pose().translate(x, y);
    graphics.pose().scale(scale, scale);
    graphics.fill(0, 0, width(font, waiting), height(waiting), BACKGROUND);
    int lineY = PADDING;
    for (QueueHud.Waiting block : waiting) {
      List<String> blockLines = block.lines();
      int partX = PADDING;
      for (QueueHud.Part part : block.title()) {
        graphics.text(font, part.text(), partX, lineY, 0xFF000000 | part.color());
        partX += font.width(part.text());
      }
      lineY += LINE_HEIGHT;
      for (int i = 1; i < blockLines.size(); i++) {
        graphics.text(font, blockLines.get(i), PADDING, lineY, i == 1 ? CommonColors.WHITE : GRAY);
        lineY += LINE_HEIGHT;
      }
      lineY += BLOCK_GAP;
    }
    graphics.pose().popMatrix();
  }
}

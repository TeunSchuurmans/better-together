package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftHud;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.CommonColors;

/**
 * Draws the current shaft and corpse counts at the position set in the config (US-03, US-24,
 * US-25).
 */
final class ShaftHudElement {
  private static final int LINE_HEIGHT = 10;

  private final ShaftDetector detector;
  private final ModConfig config;

  ShaftHudElement(ShaftDetector detector, ModConfig config) {
    this.detector = detector;
    this.config = config;
  }

  void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    if (!config.hudEnabled) {
      return;
    }
    List<String> lines = ShaftHud.lines(detector.tracker().current(), detector.corpses());
    Minecraft client = Minecraft.getInstance();
    for (int i = 0; i < lines.size(); i++) {
      graphics.text(
          client.font,
          lines.get(i),
          config.hudX,
          config.hudY + i * LINE_HEIGHT,
          CommonColors.WHITE);
    }
  }
}

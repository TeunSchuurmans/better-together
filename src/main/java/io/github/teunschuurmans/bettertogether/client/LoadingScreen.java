package io.github.teunschuurmans.bettertogether.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;

/**
 * Shown while the player's registrations load, when the Better Together screen is opened from Mod
 * Menu. Mod Menu needs a screen right away; the real one replaces this when the server answers, or
 * shows only the settings when it can't be reached.
 */
final class LoadingScreen extends Screen {
  private static final String TEXT = "Loading your shafts...";

  private final Screen parent;
  private final ApiService api;
  private boolean started;

  LoadingScreen(Screen parent, ApiService api) {
    super(Component.literal("Better Together"));
    this.parent = parent;
    this.api = api;
  }

  @Override
  protected void init() {
    if (!started) {
      started = true;
      api.load(parent, this);
    }
  }

  @Override
  public void extractRenderState(
      GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    super.extractRenderState(graphics, mouseX, mouseY, delta);
    graphics.text(
        font,
        TEXT,
        (width - font.width(TEXT)) / 2,
        height / 2 - font.lineHeight / 2,
        CommonColors.WHITE);
  }
}

package io.github.teunschuurmans.bettertogether.client;

import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens a screen on the next client tick. A command runs while the chat screen is still open, and
 * the chat screen closes right after it; opening the screen a tick later keeps it open.
 */
final class NextTickScreen {
  private static Function<Screen, Screen> pending;

  private NextTickScreen() {}

  /** Opens the screen {@code factory} builds (given the screen open then) on the next tick. */
  static void open(Function<Screen, Screen> factory) {
    pending = factory;
  }

  static void onEndTick(Minecraft client) {
    Function<Screen, Screen> factory = pending;
    if (factory != null) {
      pending = null;
      client.gui.setScreen(factory.apply(client.gui.screen()));
    }
  }
}

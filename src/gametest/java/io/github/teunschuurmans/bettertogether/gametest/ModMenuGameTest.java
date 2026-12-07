package io.github.teunschuurmans.bettertogether.gametest;

import io.github.teunschuurmans.bettertogether.client.ModMenuIntegration;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

/**
 * Clicking Better Together in Mod Menu opens the Better Together screen: first a loading screen,
 * then the real screen once the registrations load or fail to load (then with only the settings).
 */
@SuppressWarnings("UnstableApiUsage")
public class ModMenuGameTest implements FabricClientGameTest {
  @Override
  public void runTest(ClientGameTestContext context) {
    context.runOnClient(
        client -> {
          Screen parent = client.gui.screen();
          client.gui.setScreen(new ModMenuIntegration().getModConfigScreenFactory().create(parent));
        });
    context.waitFor(client -> isBetterTogetherScreen(client.gui.screen()), 200);
    context.takeScreenshot("mod-menu-config-screen");
    // Game tests must end on the title screen; closing returns to the parent.
    context.runOnClient(client -> client.gui.screen().onClose());
  }

  /** The real screen, not the loading screen that shows first (both carry the mod's name). */
  private static boolean isBetterTogetherScreen(Screen screen) {
    return screen != null
        && screen.getTitle().getString().equals("Better Together")
        && !screen.getClass().getSimpleName().equals("LoadingScreen");
  }
}

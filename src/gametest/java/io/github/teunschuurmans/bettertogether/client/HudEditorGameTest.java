package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.hud.HudPosition;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;

/**
 * US-26 with the real mouse: drag the queue HUD (sample blocks) to the bottom right, scroll on it
 * to make it bigger, and Reset puts it back. Closing the editor saves the position.
 */
@SuppressWarnings("UnstableApiUsage")
public class HudEditorGameTest implements FabricClientGameTest {
  @Override
  public void runTest(ClientGameTestContext context) {
    ModConfig config = new ModConfig();
    context.runOnClient(
        client ->
            client.gui.setScreen(new HudEditorScreen(client.gui.screen(), config, List.of())));
    context.waitTicks(5);
    context.takeScreenshot("hud-editor");

    // Grab the HUD 5 GUI pixels inside its top-left corner and drop it near the bottom right.
    double[] drag =
        context.computeOnClient(
            client -> {
              double scale = client.getWindow().getGuiScale();
              HudPosition.Point at =
                  new HudPosition.Point(
                      HudPosition.DEFAULT.offsetX(), HudPosition.DEFAULT.offsetY());
              int width = client.gui.screen().width;
              int height = client.gui.screen().height;
              return new double[] {
                (at.x() + 5) * scale,
                (at.y() + 5) * scale,
                (width - 20) * scale,
                (height - 20) * scale
              };
            });
    context.getInput().setCursorPos(drag[0], drag[1]);
    context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(1);
    context.getInput().setCursorPos((drag[0] + drag[2]) / 2, (drag[1] + drag[3]) / 2);
    context.waitTicks(1);
    context.getInput().setCursorPos(drag[2], drag[3]);
    context.waitTicks(1);
    context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    HudPosition moved = position(context);
    if (moved.corner() != HudPosition.Corner.BOTTOM_RIGHT) {
      throw new AssertionError("Dragged HUD should be anchored bottom right, got " + moved);
    }
    context.takeScreenshot("hud-editor-moved");

    // Scroll up once on the HUD: one step bigger, still in the same corner.
    double[] hud =
        context.computeOnClient(
            client -> {
              HudEditorScreen screen = (HudEditorScreen) client.gui.screen();
              HudPosition.Point at =
                  QueueHudElement.place(
                      client.font,
                      QueueHud.sample(),
                      screen.position(),
                      screen.width,
                      screen.height);
              double scale = client.getWindow().getGuiScale();
              return new double[] {(at.x() + 3) * scale, (at.y() + 3) * scale};
            });
    context.getInput().setCursorPos(hud[0], hud[1]);
    context.getInput().scroll(1);
    context.waitTicks(2);
    HudPosition bigger = position(context);
    if (bigger.scale() <= moved.scale() || bigger.corner() != moved.corner()) {
      throw new AssertionError("Scroll should scale up in place: " + moved + " -> " + bigger);
    }

    // Closing saves the position to the config.
    context.runOnClient(client -> client.gui.screen().onClose());
    context.waitTicks(2);
    if (!config.hudPosition().equals(bigger)) {
      throw new AssertionError(
          "Editor did not save " + bigger + ", config has " + config.hudPosition());
    }

    // Reset puts the default back.
    context.runOnClient(
        client ->
            client.gui.setScreen(new HudEditorScreen(client.gui.screen(), config, List.of())));
    context.waitTicks(5);
    double[] reset =
        context.computeOnClient(
            client -> {
              Button button =
                  client.gui.screen().children().stream()
                      .filter(Button.class::isInstance)
                      .map(Button.class::cast)
                      .filter(b -> b.getMessage().getString().equals("Reset"))
                      .findFirst()
                      .orElseThrow(() -> new AssertionError("Editor has no Reset button"));
              double scale = client.getWindow().getGuiScale();
              return new double[] {
                (button.getX() + button.getWidth() / 2.0) * scale,
                (button.getY() + button.getHeight() / 2.0) * scale
              };
            });
    context.getInput().setCursorPos(reset[0], reset[1]);
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    if (!position(context).equals(HudPosition.DEFAULT)) {
      throw new AssertionError("Reset should restore the default, got " + position(context));
    }
    context.runOnClient(client -> client.gui.screen().onClose());
  }

  private static HudPosition position(ClientGameTestContext context) {
    return context.computeOnClient(client -> ((HudEditorScreen) client.gui.screen()).position());
  }
}

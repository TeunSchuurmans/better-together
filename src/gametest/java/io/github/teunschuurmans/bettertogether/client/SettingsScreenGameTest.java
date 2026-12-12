package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens the Better Together screen (US-08) on all three tabs and checks the shaft list: a header
 * per section and a row per shaft. Lives in the client package to reach the package-private screen.
 * Save and quit is never pressed, so nothing is sent to a server.
 */
@SuppressWarnings("UnstableApiUsage")
public class SettingsScreenGameTest implements FabricClientGameTest {
  @Override
  public void runTest(ClientGameTestContext context) {
    RegistrationForm form = new RegistrationForm();
    form.setVanguard(true);
    form.setWaiting("Jade", true);
    form.setMinimum("Jade", CorpseType.LAPIS, 2);
    form.setMinimum("Jade", CorpseType.TUNGSTEN, 1);

    context.runOnClient(
        client ->
            client.gui.setScreen(
                BetterTogetherScreen.create(client.gui.screen(), new ModConfig(), null, form)));
    context.waitTicks(5);
    context.runOnClient(
        client -> {
          ShaftList list =
              client.gui.screen().children().stream()
                  .filter(ShaftList.class::isInstance)
                  .map(ShaftList.class::cast)
                  .findFirst()
                  .orElseThrow(() -> new AssertionError("Shafts tab shows no shaft list"));
          int expected = ShaftChoice.all().size() + ShaftChoice.Section.values().length;
          if (list.children().size() != expected) {
            throw new AssertionError(
                "Expected " + expected + " rows, got " + list.children().size());
          }
        });
    context.takeScreenshot("settings-screen-shafts");
    clickCorpseButtons(context, form);

    context.runOnClient(
        client ->
            ((BetterTogetherScreen) client.gui.screen())
                .switchTab(BetterTogetherScreen.Tab.SETTINGS));
    context.waitTicks(5);
    context.takeScreenshot("settings-screen-settings");

    context.runOnClient(
        client ->
            ((BetterTogetherScreen) client.gui.screen()).switchTab(BetterTogetherScreen.Tab.ABOUT));
    context.waitTicks(5);
    context.runOnClient(
        client -> {
          for (String label : new String[] {"GitHub", "Report a bug"}) {
            boolean found =
                client.gui.screen().children().stream()
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .anyMatch(b -> b.getMessage().getString().equals(label));
            if (!found) {
              throw new AssertionError("About tab has no \"" + label + "\" button");
            }
          }
        });
    context.takeScreenshot("settings-screen-about");
    context.runOnClient(client -> client.gui.screen().onClose());
  }

  /**
   * Clicks Jade's Lapis button with the real mouse: left raises the minimum (2 to 3), right lowers
   * it again (3 to 2).
   */
  private static void clickCorpseButtons(ClientGameTestContext context, RegistrationForm form) {
    context.runOnClient(
        client -> {
          ShaftList list = shaftList(client.gui.screen());
          ShaftList.ShaftRow jade = jadeRow(list);
          list.setScrollAmount(0);
          list.setScrollAmount(jade.getY() - list.getY() - 30);
        });
    context.waitTicks(5);
    double[] cursor =
        context.computeOnClient(
            client -> {
              Button lapis = jadeRow(shaftList(client.gui.screen())).corpseButton(CorpseType.LAPIS);
              double scale = client.getWindow().getGuiScale();
              return new double[] {
                (lapis.getX() + lapis.getWidth() / 2.0) * scale,
                (lapis.getY() + lapis.getHeight() / 2.0) * scale
              };
            });
    context.getInput().setCursorPos(cursor[0], cursor[1]);
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    expectLapis(context, form, 3, "left click");
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
    context.waitTicks(2);
    expectLapis(context, form, 2, "right click");
  }

  private static void expectLapis(
      ClientGameTestContext context, RegistrationForm form, int expected, String after) {
    int actual = context.computeOnClient(client -> form.minimum("Jade", CorpseType.LAPIS));
    if (actual != expected) {
      throw new AssertionError(
          "Jade Lapis minimum after " + after + ": expected " + expected + ", got " + actual);
    }
  }

  private static ShaftList shaftList(Screen screen) {
    return screen.children().stream()
        .filter(ShaftList.class::isInstance)
        .map(ShaftList.class::cast)
        .findFirst()
        .orElseThrow(() -> new AssertionError("Shafts tab shows no shaft list"));
  }

  private static ShaftList.ShaftRow jadeRow(ShaftList list) {
    return list.children().stream()
        .filter(ShaftList.ShaftRow.class::isInstance)
        .map(ShaftList.ShaftRow.class::cast)
        .filter(row -> row.choice().name().equals("Jade"))
        .findFirst()
        .orElseThrow(() -> new AssertionError("No Jade row"));
  }
}

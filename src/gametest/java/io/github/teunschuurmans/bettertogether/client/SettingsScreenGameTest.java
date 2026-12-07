package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Opens the Better Together screen (US-08) on both tabs and checks the shaft list: a header per
 * section and a row per shaft. Lives in the client package to reach the package-private screen.
 * Done is never pressed, so nothing is sent to a server.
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

    context.runOnClient(client -> ((BetterTogetherScreen) client.gui.screen()).switchTab(true));
    context.waitTicks(5);
    context.takeScreenshot("settings-screen-settings");
    context.runOnClient(client -> client.gui.screen().onClose());
  }
}

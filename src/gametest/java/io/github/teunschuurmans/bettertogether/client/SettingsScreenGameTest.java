package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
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
          // Lapis-only minimums: gem rows show one slider at the saved value, ores none.
          AbstractSliderButton lapis = jadeRow(list).lapisSlider();
          if (lapis == null || !lapis.getMessage().getString().equals("2 Lapis")) {
            throw new AssertionError(
                "Jade should show a Lapis slider at 2, got "
                    + (lapis == null ? "none" : lapis.getMessage().getString()));
          }
        });
    context.takeScreenshot("settings-screen-shafts");
    clickLapisSlider(context, form);
    clickUsePoints(context, form);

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
   * Clicks Jade's Lapis slider with the real mouse: three quarters along sets 3, the left end sets
   * 0 ("0 Lapis").
   */
  private static void clickLapisSlider(ClientGameTestContext context, RegistrationForm form) {
    context.runOnClient(
        client -> {
          ShaftList list = shaftList(client.gui.screen());
          ShaftList.ShaftRow jade = jadeRow(list);
          list.setScrollAmount(0);
          list.setScrollAmount(jade.getY() - list.getY() - 30);
        });
    context.waitTicks(5);
    clickAt(context, 0.75);
    expectLapis(context, form, 3, "click at three quarters");
    clickAt(context, 0.0);
    expectLapis(context, form, 0, "click at the left end");
    String label =
        context.computeOnClient(
            client ->
                jadeRow(shaftList(client.gui.screen())).lapisSlider().getMessage().getString());
    if (!label.equals("0 Lapis")) {
      throw new AssertionError("Slider at 0 should say 0 Lapis, got " + label);
    }
  }

  /** Unticks Jade's "Use points" box with the real mouse: the form stops using points there. */
  private static void clickUsePoints(ClientGameTestContext context, RegistrationForm form) {
    double[] cursor =
        context.computeOnClient(
            client -> {
              Checkbox box = jadeRow(shaftList(client.gui.screen())).usePointsBox();
              if (!box.visible || !box.selected()) {
                throw new AssertionError("Jade should show a ticked Use points box");
              }
              double scale = client.getWindow().getGuiScale();
              return new double[] {
                (box.getX() + 5) * scale, (box.getY() + box.getHeight() / 2.0) * scale
              };
            });
    context.getInput().setCursorPos(cursor[0], cursor[1]);
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    boolean uses = context.computeOnClient(client -> form.usesPoints("JADE"));
    if (uses) {
      throw new AssertionError("Unticking Use points should turn points off for Jade");
    }
  }

  /** Left-clicks Jade's slider at a position from 0.0 (left end) to 1.0 (right end). */
  private static void clickAt(ClientGameTestContext context, double position) {
    double[] cursor =
        context.computeOnClient(
            client -> {
              AbstractSliderButton slider = jadeRow(shaftList(client.gui.screen())).lapisSlider();
              double scale = client.getWindow().getGuiScale();
              // The handle is 8 wide; vanilla maps x - 4 over width - 8 to 0..1.
              return new double[] {
                (slider.getX() + 4 + position * (slider.getWidth() - 8)) * scale,
                (slider.getY() + slider.getHeight() / 2.0) * scale
              };
            });
    context.getInput().setCursorPos(cursor[0], cursor[1]);
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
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

package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels;
import io.github.teunschuurmans.bettertogether.core.api.ConnectionText;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;

/**
 * The Better Together screen (US-08) with two tabs: the shafts the player waits for, in one list
 * with a section per kind of shaft, and the mod's settings. Save and quit saves the settings and
 * sends the whole registration list to the server once; Cancel and Escape forget the changes.
 */
final class BetterTogetherScreen extends Screen {
  private static final int TAB_WIDTH = 100;
  private static final int BUTTON_HEIGHT = 20;
  private static final int LIST_TOP = 48;
  private static final int FOOTER = 36;
  private static final int YELLOW = 0xFFFFFF55;

  private final Screen parent;
  private final ModConfig config;
  private final ApiService api;
  private final RegistrationForm form;

  private boolean settingsTab;
  private boolean hudEnabled;
  private String serverUrl;

  private BetterTogetherScreen(
      Screen parent, ModConfig config, ApiService api, RegistrationForm form) {
    super(Component.literal("Better Together"));
    this.parent = parent;
    this.config = config;
    this.api = api;
    this.form = form;
    this.hudEnabled = config.hudEnabled;
    this.serverUrl = config.serverUrl;
    this.settingsTab = form == null;
  }

  /**
   * Builds the screen.
   *
   * @param form the player's registrations, or null when they could not be loaded (then the
   *     settings tab opens, so a wrong server URL can be fixed)
   */
  static Screen create(Screen parent, ModConfig config, ApiService api, RegistrationForm form) {
    return new BetterTogetherScreen(parent, config, api, form);
  }

  @Override
  protected void init() {
    int tabsLeft = width / 2 - TAB_WIDTH - 2;
    Button shafts =
        Button.builder(Component.literal("Shafts"), b -> switchTab(false))
            .bounds(tabsLeft, 22, TAB_WIDTH, BUTTON_HEIGHT)
            .build();
    Button settings =
        Button.builder(Component.literal("Settings"), b -> switchTab(true))
            .bounds(tabsLeft + TAB_WIDTH + 4, 22, TAB_WIDTH, BUTTON_HEIGHT)
            .build();
    // The open tab's button is greyed out, like a selected tab.
    shafts.active = settingsTab;
    settings.active = !settingsTab;
    addRenderableWidget(shafts);
    addRenderableWidget(settings);

    if (settingsTab) {
      initSettings();
    } else if (form != null) {
      addRenderableWidget(
          new ShaftList(
              minecraft, width, height - LIST_TOP - FOOTER, LIST_TOP, form, ShaftChoice.all()));
    }

    int footerY = height - FOOTER + 8;
    addRenderableWidget(
        Button.builder(Component.literal("Cancel"), b -> onClose())
            .bounds(width / 2 - 154, footerY, 150, BUTTON_HEIGHT)
            .build());
    addRenderableWidget(
        Button.builder(Component.literal("Save and quit"), b -> saveAndClose())
            .bounds(width / 2 + 4, footerY, 150, BUTTON_HEIGHT)
            .build());
  }

  private void initSettings() {
    int left = width / 2 - 155;
    addRenderableWidget(
        Button.builder(
                hudLabel(),
                b -> {
                  hudEnabled = !hudEnabled;
                  b.setMessage(hudLabel());
                })
            .bounds(left, LIST_TOP + 8, 200, BUTTON_HEIGHT)
            .build());
    addRenderableWidget(
        Button.builder(
                Component.literal("Move HUD..."),
                b ->
                    minecraft.gui.setScreen(
                        new HudEditorScreen(this, config, api == null ? List.of() : api.waiting())))
            .bounds(left + 206, LIST_TOP + 8, 104, BUTTON_HEIGHT)
            .build());

    EditBox url =
        new EditBox(font, left, LIST_TOP + 52, 310, BUTTON_HEIGHT, Component.literal("Server URL"));
    url.setMaxLength(256);
    url.setValue(serverUrl);
    url.setResponder(value -> serverUrl = value);
    addRenderableWidget(url);
  }

  private Component hudLabel() {
    return Component.literal("Queue HUD: ")
        .append(
            hudEnabled
                ? Component.literal("On").withStyle(ChatFormatting.GREEN)
                : Component.literal("Off").withStyle(ChatFormatting.RED));
  }

  void switchTab(boolean settings) {
    settingsTab = settings;
    rebuildWidgets();
  }

  @Override
  public void extractRenderState(
      GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    super.extractRenderState(graphics, mouseX, mouseY, delta);
    centered(graphics, title.getString(), 8, CommonColors.WHITE);
    if (settingsTab) {
      int left = width / 2 - 155;
      graphics.text(
          font,
          "Server URL (leave as is unless you run a test server)",
          left,
          LIST_TOP + 40,
          0xFFA0A0A0);
      if (api != null) {
        ConnectionText.Label status =
            ConnectionText.label(api.status().state(), api.live(), api.paused());
        graphics.text(font, "Status: ", left, LIST_TOP + 78, 0xFFA0A0A0);
        graphics.text(
            font,
            status.text(),
            left + font.width("Status: "),
            LIST_TOP + 78,
            0xFF000000 | status.color());
      }
      if (form == null) {
        centered(
            graphics,
            "Could not load your shafts. Check the server URL, then open this screen again.",
            LIST_TOP + 100,
            YELLOW);
      }
    } else if (form == null) {
      centered(graphics, "Could not load your shafts.", LIST_TOP + 20, YELLOW);
    }
  }

  private void centered(GuiGraphicsExtractor graphics, String text, int y, int color) {
    graphics.text(font, text, (width - font.width(text)) / 2, y, color);
  }

  private void saveAndClose() {
    config.hudEnabled = hudEnabled;
    config.serverUrl = serverUrl.trim();
    config.save();
    api.reconfigure(config);
    if (form != null) {
      save(api, form);
    }
    onClose();
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(parent);
  }

  private static void save(ApiService api, RegistrationForm form) {
    ApiModels.RegistrationList list = form.toList();
    api.submit(a -> a.saveRegistrations(list), api::remember)
        .exceptionally(
            e -> {
              Throwable cause = e.getCause() == null ? e : e.getCause();
              if (cause instanceof ApiException apiError && !apiError.isOffline()) {
                api.tell(ChatLine.error().text("Not saved. " + apiError.getMessage()).build());
              }
              return null;
            });
  }
}

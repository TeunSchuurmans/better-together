package io.github.teunschuurmans.bettertogether.client;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The Better Together screen, built with YACL (US-08): which shafts to wait for, and the mod's
 * settings. Saving sends the whole registration list to the server once.
 */
final class BetterTogetherScreen {
  private BetterTogetherScreen() {}

  /**
   * Builds the screen.
   *
   * @param form the player's registrations, or null when they could not be loaded (then only the
   *     settings are shown)
   */
  static Screen create(Screen parent, ModConfig config, ApiService api, RegistrationForm form) {
    YetAnotherConfigLib.Builder builder =
        YetAnotherConfigLib.createBuilder().title(Component.literal("Better Together"));
    if (form != null) {
      builder.category(shafts(form)).category(gemOre(form));
    }
    builder.category(settings(config));
    builder.save(
        () -> {
          config.save();
          api.reconfigure(config);
          if (form != null) {
            save(api, form);
          }
        });
    return builder.build().generateScreen(parent);
  }

  private static void save(ApiService api, RegistrationForm form) {
    ApiModels.RegistrationList list = form.toList();
    int queues = form.queueCount();
    api.submit(
            a -> a.saveRegistrations(list),
            saved ->
                api.tell(
                    Component.literal(
                            "Better Together: saved, you wait for "
                                + queues
                                + (queues == 1 ? " shaft type." : " shaft types."))
                        .withStyle(ChatFormatting.GREEN)))
        .exceptionally(
            e -> {
              Throwable cause = e.getCause() == null ? e : e.getCause();
              if (cause
                      instanceof
                      io.github.teunschuurmans.bettertogether.core.api.ApiException apiError
                  && !apiError.isOffline()) {
                api.tell(
                    Component.literal("Better Together: not saved. " + apiError.getMessage())
                        .withStyle(ChatFormatting.RED));
              }
              return null;
            });
  }

  private static ConfigCategory shafts(RegistrationForm form) {
    ConfigCategory.Builder category =
        ConfigCategory.createBuilder()
            .name(Component.literal("Vanguard & Crystal"))
            .tooltip(Component.literal("Finders of these shafts can invite up to 3 players."));
    category.option(
        Option.<Boolean>createBuilder()
            .name(Component.literal("Vanguard"))
            .description(OptionDescription.of(Component.literal("Wait for Vanguard shafts.")))
            .binding(false, form::vanguard, form::setVanguard)
            .controller(TickBoxControllerBuilder::create)
            .build());
    OptionGroup.Builder crystals =
        OptionGroup.createBuilder()
            .name(Component.literal("Crystal shafts"))
            .description(
                OptionDescription.of(Component.literal("Tick every crystal type you want.")));
    for (ShaftType type : RegistrationForm.typesOf(ShaftCategory.CRYSTAL)) {
      crystals.option(
          Option.<Boolean>createBuilder()
              .name(Component.literal(type.displayName()))
              .binding(false, () -> form.crystal(type), value -> form.setCrystal(type, value))
              .controller(TickBoxControllerBuilder::create)
              .build());
    }
    return category.group(crystals.build()).build();
  }

  private static ConfigCategory gemOre(RegistrationForm form) {
    ConfigCategory.Builder category =
        ConfigCategory.createBuilder()
            .name(Component.literal("Gemstone & ore"))
            .tooltip(
                Component.literal(
                    "The finder invites 1 player, who mines the shaft alone. Set the minimum"
                        + " corpses you want; 0 means any."));
    for (ShaftType type : RegistrationForm.typesOf(ShaftCategory.GEMSTONE_ORE)) {
      OptionGroup.Builder group =
          OptionGroup.createBuilder().name(Component.literal(type.displayName())).collapsed(true);
      group.option(
          Option.<Boolean>createBuilder()
              .name(Component.literal("Wait for " + type.displayName()))
              .binding(false, () -> form.waiting(type), value -> form.setWaiting(type, value))
              .controller(TickBoxControllerBuilder::create)
              .build());
      for (CorpseType corpse : CorpseType.values()) {
        group.option(
            Option.<Integer>createBuilder()
                .name(Component.literal("Minimum " + corpse.displayName() + " corpses"))
                .description(
                    OptionDescription.of(
                        Component.literal("Only counts while you wait for this shaft.")))
                .binding(
                    0,
                    () -> form.minimum(type, corpse),
                    value -> form.setMinimum(type, corpse, value))
                .controller(
                    option ->
                        IntegerSliderControllerBuilder.create(option)
                            .range(0, RegistrationForm.MAX_MINIMUM)
                            .step(1))
                .build());
      }
      category.group(group.build());
    }
    return category.build();
  }

  private static ConfigCategory settings(ModConfig config) {
    return ConfigCategory.createBuilder()
        .name(Component.literal("Settings"))
        .option(
            Option.<Boolean>createBuilder()
                .name(Component.literal("Show shaft HUD"))
                .binding(true, () -> config.hudEnabled, value -> config.hudEnabled = value)
                .controller(TickBoxControllerBuilder::create)
                .build())
        .option(
            Option.<String>createBuilder()
                .name(Component.literal("Server URL"))
                .description(
                    OptionDescription.of(
                        Component.literal(
                            "The Better Together server. Leave as is unless you run a test"
                                + " server.")))
                .binding(
                    "http://localhost:8080",
                    () -> config.serverUrl,
                    value -> config.serverUrl = value.trim())
                .controller(StringControllerBuilder::create)
                .build())
        .build();
  }
}

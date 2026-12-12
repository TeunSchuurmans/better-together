package io.github.teunschuurmans.bettertogether.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.hud.HudPosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Player settings, stored as {@code config/bettertogether.json}. The server is not a setting (see
 * {@link io.github.teunschuurmans.bettertogether.core.api.ServerAddress}): a {@code serverUrl} left
 * in an older file is ignored and dropped on the next save.
 */
final class ModConfig {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  /** Whether the queue HUD is shown while the player waits for shafts. */
  boolean hudEnabled = true;

  /**
   * Queue HUD position (US-26): the screen corner it is anchored to, the distance in GUI pixels
   * from that corner, and its scale. Older configs have only {@code hudX}/{@code hudY}, which then
   * count from the top left as before.
   */
  String hudCorner = HudPosition.DEFAULT.corner().name();

  int hudX = HudPosition.DEFAULT.offsetX();

  int hudY = HudPosition.DEFAULT.offsetY();

  float hudScale = HudPosition.DEFAULT.scale();

  HudPosition hudPosition() {
    return new HudPosition(HudPosition.Corner.parse(hudCorner), hudX, hudY, hudScale);
  }

  void setHudPosition(HudPosition position) {
    hudCorner = position.corner().name();
    hudX = position.offsetX();
    hudY = position.offsetY();
    hudScale = position.scale();
  }

  private static Path path() {
    return FabricLoader.getInstance().getConfigDir().resolve(BetterTogetherClient.MOD_ID + ".json");
  }

  static ModConfig load() {
    Path path = path();
    if (Files.exists(path)) {
      try {
        ModConfig config = GSON.fromJson(Files.readString(path), ModConfig.class);
        if (config != null) {
          return config;
        }
      } catch (IOException | JsonParseException e) {
        LOGGER.warn("Could not read {}, using defaults", path, e);
      }
    }
    return new ModConfig();
  }

  void save() {
    Path path = path();
    try {
      Files.createDirectories(path.getParent());
      Files.writeString(path, GSON.toJson(this));
    } catch (IOException e) {
      LOGGER.warn("Could not save {}", path, e);
    }
  }
}

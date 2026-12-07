package io.github.teunschuurmans.bettertogether.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Player settings, stored as {@code config/bettertogether.json}. */
final class ModConfig {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  /** Whether the shaft HUD line is shown. */
  boolean hudEnabled = true;

  /** HUD position in GUI pixels from the top-left corner. Below most other mods' top-left text. */
  int hudX = 4;

  int hudY = 60;

  /**
   * Queue HUD position in GUI pixels from the top-left corner, below the shaft HUD and its status
   * line. The queue HUD has no off switch: it shows whenever the player waits for a shaft.
   */
  int queueHudX = 4;

  int queueHudY = 104;

  /**
   * Better Together server. Until the public server exists (M5) this points at a local {@code
   * docker compose} stack.
   */
  String serverUrl = "http://localhost:8080";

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

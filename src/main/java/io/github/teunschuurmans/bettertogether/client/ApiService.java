package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels;
import io.github.teunschuurmans.bettertogether.core.api.BetterTogetherApi;
import io.github.teunschuurmans.bettertogether.core.api.ConnectionStatus;
import io.github.teunschuurmans.bettertogether.core.api.HypixelAddress;
import io.github.teunschuurmans.bettertogether.core.api.JdkHttpTransport;
import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs API calls on a background thread and tells the player about connection changes once, with a
 * short line on their own screen. Logs in automatically only when the player joins Hypixel.
 */
final class ApiService {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  private final Minecraft client;
  private final ModConfig config;
  private volatile BetterTogetherApi api;
  private String serverUrl;
  static final int GREEN = 0xFF55FF55;
  static final int YELLOW = 0xFFFFFF55;
  static final int RED = 0xFFFF5555;
  static final int WHITE = 0xFFFFFFFF;
  private static final long NOTICE_MILLIS = 8_000;

  private final ConnectionStatus status = new ConnectionStatus();
  private volatile List<QueueHud.Waiting> waiting = List.of();
  private volatile Notice notice;
  private final ExecutorService executor =
      Executors.newSingleThreadExecutor(
          runnable -> {
            Thread thread = new Thread(runnable, "Better Together API");
            thread.setDaemon(true);
            return thread;
          });

  ApiService(Minecraft client, ModConfig config) {
    this.client = client;
    this.config = config;
    reconfigure(config);
  }

  /** Points the client at the configured server; a new URL means a new login. */
  synchronized void reconfigure(ModConfig config) {
    if (config.serverUrl.equals(serverUrl)) {
      return;
    }
    serverUrl = config.serverUrl;
    api =
        new BetterTogetherApi(
            config.serverUrl, new JdkHttpTransport(), new MinecraftSessionJoiner(client));
  }

  /**
   * Opens the Better Together screen with the player's registrations. When they can't be loaded,
   * the screen still opens with the settings, so a wrong server URL can be fixed there.
   */
  void openScreen() {
    load(client.gui.screen(), null);
  }

  /**
   * Loads the registrations, then opens the Better Together screen over {@code parent}. When {@code
   * waiting} is set (the loading screen Mod Menu shows), the screen only opens if the player is
   * still looking at it, so closing the loading screen early cancels the open.
   */
  void load(Screen parent, Screen waiting) {
    submit(
            BetterTogetherApi::registrations,
            list -> {
              remember(list);
              show(parent, waiting, RegistrationForm.from(list));
            })
        .exceptionally(
            e -> {
              client.execute(() -> show(parent, waiting, null));
              return null;
            });
  }

  private void show(Screen parent, Screen waiting, RegistrationForm form) {
    if (waiting != null && client.gui.screen() != waiting) {
      return;
    }
    client.gui.setScreen(BetterTogetherScreen.create(parent, config, this, form));
  }

  BetterTogetherApi api() {
    return api;
  }

  ConnectionStatus status() {
    return status;
  }

  /** Called when the player joins a server: logs in on Hypixel only, never elsewhere. */
  void onJoinServer() {
    ServerData server = client.getCurrentServer();
    if (server == null || !HypixelAddress.matches(server.ip)) {
      return;
    }
    if (!api.isLoggedIn() && status.mayRetry(System.currentTimeMillis())) {
      loginAndLoad();
    }
  }

  /** Logs in, then loads the registrations for the queue HUD. */
  CompletableFuture<ApiModels.RegistrationList> loginAndLoad() {
    return submit(
        a -> {
          a.login();
          return a.registrations();
        },
        this::remember);
  }

  /** Keeps the player's registrations for the queue HUD; call on the render thread. */
  void remember(ApiModels.RegistrationList list) {
    waiting = QueueHud.from(list);
  }

  /** The shafts the player waits for, for the queue HUD; empty when not logged in. */
  List<QueueHud.Waiting> waiting() {
    return api.isLoggedIn() ? waiting : List.of();
  }

  /** A call to run in the background. */
  interface Call<T> {
    T run(BetterTogetherApi api) throws ApiException;
  }

  /**
   * Runs {@code call} off the render thread. {@code onSuccess} runs on the render thread. Failures
   * update the connection status and are shown once.
   */
  <T> CompletableFuture<T> submit(Call<T> call, Consumer<T> onSuccess) {
    CompletableFuture<T> result = new CompletableFuture<>();
    executor.execute(
        () -> {
          try {
            T value = call.run(api);
            if (status.onSuccess()) {
              tell("Better Together is back online.", GREEN);
            }
            client.execute(() -> onSuccess.accept(value));
            result.complete(value);
          } catch (ApiException e) {
            LOGGER.info("Better Together API call failed: {}", e.code());
            if (status.onFailure(e, System.currentTimeMillis())) {
              tell(describe(e), YELLOW);
            }
            result.completeExceptionally(e);
          } catch (RuntimeException e) {
            LOGGER.warn("Better Together API call crashed", e);
            result.completeExceptionally(e);
          }
        });
    return result;
  }

  static String describe(ApiException e) {
    if (e.isUpdateRequired()) {
      return "Better Together: " + e.getMessage();
    }
    if (e.isOffline()) {
      return "Better Together offline. It will retry by itself; the game keeps working.";
    }
    return "Better Together: " + e.getMessage();
  }

  /**
   * Shows a short status line on the player's own screen for a few seconds (drawn by {@link
   * StatusHudElement}). Nothing is sent anywhere.
   */
  void tell(String message, int color) {
    notice = new Notice(message, color, System.currentTimeMillis() + NOTICE_MILLIS);
  }

  /** The status line to show now, or null. */
  Notice notice() {
    Notice current = notice;
    return current != null && current.until() > System.currentTimeMillis() ? current : null;
  }

  /** A status line and when it disappears. */
  record Notice(String text, int color, long until) {}
}

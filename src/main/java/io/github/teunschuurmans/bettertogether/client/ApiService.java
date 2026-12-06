package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.BetterTogetherApi;
import io.github.teunschuurmans.bettertogether.core.api.ConnectionStatus;
import io.github.teunschuurmans.bettertogether.core.api.HypixelAddress;
import io.github.teunschuurmans.bettertogether.core.api.JdkHttpTransport;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs API calls on a background thread and tells the player about connection changes once, in
 * their own chat. Logs in automatically only when the player joins Hypixel.
 */
final class ApiService {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  private final Minecraft client;
  private final ModConfig config;
  private volatile BetterTogetherApi api;
  private String serverUrl;
  private final ConnectionStatus status = new ConnectionStatus();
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
    submit(
            BetterTogetherApi::registrations,
            list ->
                client.setScreen(
                    BetterTogetherScreen.create(
                        client.screen, config, this, RegistrationForm.from(list))))
        .exceptionally(
            e -> {
              client.execute(
                  () ->
                      client.setScreen(
                          BetterTogetherScreen.create(client.screen, config, this, null)));
              return null;
            });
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
      submit(BetterTogetherApi::login, player -> {});
    }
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
              tell(
                  Component.literal("Better Together is back online.")
                      .withStyle(ChatFormatting.GREEN));
            }
            client.execute(() -> onSuccess.accept(value));
            result.complete(value);
          } catch (ApiException e) {
            LOGGER.info("Better Together API call failed: {}", e.code());
            if (status.onFailure(e, System.currentTimeMillis())) {
              tell(Component.literal(describe(e)).withStyle(ChatFormatting.YELLOW));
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

  /** Prints to the player's own chat only. */
  void tell(Component message) {
    client.execute(
        () -> {
          if (client.player != null) {
            client.player.displayClientMessage(message, false);
          }
        });
  }
}

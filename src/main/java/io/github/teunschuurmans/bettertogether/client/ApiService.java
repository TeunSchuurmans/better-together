package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.ApiModels;
import io.github.teunschuurmans.bettertogether.core.api.BetterTogetherApi;
import io.github.teunschuurmans.bettertogether.core.api.ConnectionStatus;
import io.github.teunschuurmans.bettertogether.core.api.ConnectionText;
import io.github.teunschuurmans.bettertogether.core.api.FinderReports;
import io.github.teunschuurmans.bettertogether.core.api.HypixelAddress;
import io.github.teunschuurmans.bettertogether.core.api.JdkHttpTransport;
import io.github.teunschuurmans.bettertogether.core.api.JdkWsTransport;
import io.github.teunschuurmans.bettertogether.core.api.LiveQueue;
import io.github.teunschuurmans.bettertogether.core.api.OfferBook;
import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.api.QueueSocket;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ServerAddress;
import io.github.teunschuurmans.bettertogether.core.api.WsModels;
import io.github.teunschuurmans.bettertogether.core.party.PartyChat;
import io.github.teunschuurmans.bettertogether.core.party.WaiterBook;
import io.github.teunschuurmans.bettertogether.core.shaft.Corpse;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import java.util.Optional;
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
 * line in their own chat. Logs in automatically only when the player joins Hypixel, and keeps the
 * live queue connection open while they are there.
 */
final class ApiService {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  private final Minecraft client;
  private final ModConfig config;
  private final String serverUrl = ServerAddress.current();
  private final BetterTogetherApi api;

  private final ConnectionStatus status = new ConnectionStatus();
  private volatile List<QueueHud.Waiting> waiting = List.of();
  private volatile ApiModels.RegistrationList registrations;
  private final LiveQueue live = new LiveQueue(new LiveListener(), System::currentTimeMillis);
  private volatile QueueSocket socket;
  // Finder state; touched on the render thread only.
  private final FinderReports finder = new FinderReports();
  private final OfferBook offers = new OfferBook();
  private final WaiterBook waiter = new WaiterBook(System::currentTimeMillis);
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
    this.api =
        new BetterTogetherApi(
            serverUrl, new JdkHttpTransport(), new MinecraftSessionJoiner(client));
    this.socket = new QueueSocket(serverUrl, new JdkWsTransport(), new Tokens(), live);
    if (ServerAddress.overridden()) {
      LOGGER.warn("Using a custom Better Together server: {}", serverUrl);
    }
  }

  /** The server this client talks to; only differs from the official one in developer builds. */
  String serverUrl() {
    return serverUrl;
  }

  /**
   * Opens the Better Together screen with the player's registrations. When they can't be loaded,
   * the screen still opens with the settings. Closing it goes straight back to the game: the
   * command is typed in the chat screen, which must not come back with the command still in it.
   */
  void openScreen() {
    load(null, null);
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
      live.stop();
      closeSocket();
      return;
    }
    live.start();
    if (!api.isLoggedIn() && status.mayRetry(System.currentTimeMillis())) {
      loginAndLoad();
    }
  }

  /**
   * Called when the player leaves a server: the live queue closes, so their place stops growing.
   */
  void onDisconnect() {
    live.stop();
    closeSocket();
  }

  /** Each client tick: opens the live queue connection when it should be open and is not. */
  void onEndTick(Minecraft ignored) {
    if (!live.beginConnect(api.isLoggedIn(), status.mayRetry(System.currentTimeMillis()))) {
      return;
    }
    QueueSocket current = socket;
    submit(
            a -> {
              current.connect();
              return Boolean.TRUE;
            },
            ok -> {})
        .whenComplete(
            (ok, e) -> {
              if (e == null) {
                live.connected();
              } else {
                live.connectFailed();
              }
            });
  }

  /**
   * Each read of the sidebar and tab list: tells the live queue about the shaft the player found,
   * so waiters can be offered. Render thread.
   */
  void onShaftRead(Optional<ShaftType> current, Optional<String> server, List<Corpse> corpses) {
    for (Object message : finder.update(current, server, corpses)) {
      if (message instanceof WsModels.LeftShaft) {
        offers.clear();
      }
      send(message);
    }
  }

  /** The player sent a command; when it invites an offered waiter, the server hears of it. */
  void onCommand(String command) {
    offers.onCommand(command).ifPresent(this::send);
  }

  /**
   * A Hypixel line arrived. As a finder: it may confirm an invite the player sent, or that an
   * invited waiter joined. As a waiter: it may show the finder's invite or that the player joined
   * their party. Read-only.
   */
  void onGameMessage(String message) {
    PartyChat.invite(message)
        .flatMap(invite -> offers.onInviteConfirmed(invite.invitee()))
        .ifPresent(this::send);
    PartyChat.memberJoined(message).flatMap(offers::onMemberJoined).ifPresent(this::send);
    waiter.onChat(message).forEach(this::send);
  }

  private void send(Object message) {
    QueueSocket current = socket;
    if (current != null) {
      current.send(message);
    }
  }

  private void closeSocket() {
    QueueSocket current = socket;
    if (current != null) {
      current.close();
    }
  }

  /**
   * Flips pause for all the player's queues ({@code /bt pause}). While paused their waiting time
   * does not grow and they get no invites.
   *
   * @return false when the live queue is not connected
   */
  boolean togglePause() {
    WsModels.SetPaused message = live.togglePause();
    QueueSocket current = socket;
    return message != null && current != null && current.send(message);
  }

  /** Whether the player's queues are paused, as the server last said. */
  boolean paused() {
    return live.paused();
  }

  /** The player's points as the server last said, or null before it said. */
  Integer points() {
    return live.points();
  }

  /** Whether the live queue is connected. */
  boolean live() {
    return live.live();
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
    registrations = list;
    refresh();
  }

  /** Rebuilds the HUD blocks from the registrations and the live places; render thread only. */
  private void refresh() {
    waiting = live.hud(registrations);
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
            ConnectionStatus.State before = status.state();
            if (status.onSuccess()) {
              tellIfAny(ConnectionText.recovered(before));
            }
            client.execute(() -> onSuccess.accept(value));
            result.complete(value);
          } catch (ApiException e) {
            LOGGER.info("Better Together API call failed: {}", e.code());
            if (status.onFailure(e, System.currentTimeMillis())) {
              tellIfAny(ConnectionText.failure(e));
            }
            result.completeExceptionally(e);
          } catch (RuntimeException e) {
            LOGGER.warn("Better Together API call crashed", e);
            result.completeExceptionally(e);
          }
        });
    return result;
  }

  // Offline is shown in the HUD and settings, not in chat (Teun, 2026-12-08).
  private void tellIfAny(ChatLine line) {
    if (line != null) {
      tell(line);
    }
  }

  /**
   * Shows a line in the player's own chat, like command feedback. It is a local client message:
   * nothing is sent to the server or to other players.
   */
  void tell(ChatLine line) {
    Chat.show(client, line);
  }

  /** The live queue's session token: the API's, which logs in first when needed. Never logged. */
  private final class Tokens implements QueueSocket.TokenSource {
    @Override
    public String token() throws ApiException {
      return api.sessionToken();
    }

    @Override
    public void invalidate() {
      api.logout();
    }
  }

  /** Brings live queue changes to the render thread and the player's chat. */
  private final class LiveListener implements LiveQueue.Listener {
    @Override
    public void changed() {
      client.execute(ApiService.this::refresh);
    }

    @Override
    public void failed(ApiException e) {
      if (status.onFailure(e, System.currentTimeMillis())) {
        tellIfAny(ConnectionText.failure(e));
      }
    }

    @Override
    public void tell(ChatLine line) {
      ApiService.this.tell(line);
    }

    @Override
    public void welcomed() {
      client.execute(
          () -> {
            WsModels.Sighting sighting = finder.current();
            if (sighting != null) {
              send(sighting);
            }
          });
    }

    @Override
    public void invited(WsModels.Invited invited) {
      client.execute(
          () -> {
            ApiService.this.tell(WaiterBook.headsUp(invited));
            waiter.onInvited(invited).forEach(ApiService.this::send);
          });
    }

    @Override
    public void offers(WsModels.Offers update) {
      client.execute(
          () -> {
            ChatLine line = offers.onOffers(update);
            if (line != null) {
              ApiService.this.tell(line);
            }
          });
    }
  }
}

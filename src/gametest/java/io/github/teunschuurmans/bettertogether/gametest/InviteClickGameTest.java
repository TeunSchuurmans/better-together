package io.github.teunschuurmans.bettertogether.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.client.GameTestChat;
import io.github.teunschuurmans.bettertogether.core.api.ApiException;
import io.github.teunschuurmans.bettertogether.core.api.JdkWsTransport;
import io.github.teunschuurmans.bettertogether.core.api.OfferBook;
import io.github.teunschuurmans.bettertogether.core.api.QueueSocket;
import io.github.teunschuurmans.bettertogether.core.api.WsModels;
import io.github.teunschuurmans.bettertogether.core.party.PartyChat;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;

/**
 * Scenario S8, mod half (US-12): the finder's [Invite] button. Offers arrive over a live queue
 * connection ({@link FakeQueueServer}), the mod's chat line shows them, and a real mouse click on
 * [Invite] in the chat screen sends exactly one {@code /p invite} to the (mock Hypixel) server. The
 * mod reports {@code invite_sent} once, from Hypixel's "invited" line, and never sends any command
 * on its own.
 *
 * <p>The offers-to-chat and chat-to-report steps use the same core classes ({@link OfferBook},
 * {@link PartyChat}, {@link QueueSocket}) the mod's ApiService wires together; ApiService itself
 * only connects on Hypixel's address, which a local test server doesn't have.
 */
@SuppressWarnings("UnstableApiUsage")
public class InviteClickGameTest implements FabricClientGameTest {
  private static final int TIMEOUT_TICKS = 100;
  private static final String TOKEN = "fake-queue-token";
  private static final AtomicReference<Consumer<String>> GAME_LINES = new AtomicReference<>();

  static {
    ClientReceiveMessageEvents.GAME.register(
        (message, overlay) -> {
          Consumer<String> listener = GAME_LINES.get();
          if (!overlay && listener != null) {
            listener.accept(message.getString());
          }
        });
  }

  @Override
  public void runTest(ClientGameTestContext context) {
    Properties properties = new Properties();
    properties.setProperty("online-mode", "false");
    OfferBook offers = new OfferBook();

    try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
        TestDedicatedServerConnection connection = server.connect();
        FakeQueueServer queue = new FakeQueueServer(TOKEN);
        LogCapture log = LogCapture.attach()) {
      connection.waitForChunksRender();
      server.runOnServer(
          s -> {
            MockParty.reset();
            MockParty.addFakePlayer("Waiter1");
            MockParty.addFakePlayer("Waiter2");
          });

      Minecraft client = context.computeOnClient(c -> c);
      QueueSocket socket =
          new QueueSocket(
              queue.url(),
              new JdkWsTransport(),
              new QueueSocket.TokenSource() {
                @Override
                public String token() {
                  return TOKEN;
                }

                @Override
                public void invalidate() {}
              },
              new QueueSocket.Events() {
                @Override
                public void onOffers(WsModels.Offers update) {
                  client.execute(
                      () -> {
                        ChatLine line = offers.onOffers(update);
                        if (line != null) {
                          GameTestChat.show(client, line);
                        }
                      });
                }
              });
      GAME_LINES.set(
          message ->
              PartyChat.invite(message)
                  .flatMap(invite -> offers.onInviteConfirmed(invite.invitee()))
                  .ifPresent(socket::send));
      try {
        connect(socket);
        context.waitFor(c -> socket.isReady(), TIMEOUT_TICKS);
        ChatRecorder.clear();
        log.clear();

        // The server offers two waiters; the mod shows one line with two buttons.
        queue.sendToAll(
            "{\"type\":\"offers\",\"shaftType\":\"RUBY_CRYSTAL\",\"slots\":3,\"waiters\":["
                + "{\"name\":\"Waiter1\",\"invited\":false},"
                + "{\"name\":\"Waiter2\",\"invited\":false}]}");
        context.waitFor(c -> log.anyContains("Waiting for your"), TIMEOUT_TICKS);
        assertEquals(List.of(), ChatRecorder.sent(), "commands before any click");

        // One real click on Waiter1's [Invite] = exactly one /p invite.
        context.runOnClient(c -> c.gui.setScreen(new ChatScreen("", false)));
        context.waitTicks(5);
        click(context, "/p invite Waiter1");
        context.waitFor(
            c -> log.anyContains("Player0 invited Waiter1 to the party!"), TIMEOUT_TICKS);
        context.waitTicks(5);
        assertEquals(List.of("/p invite Waiter1"), ChatRecorder.sent(), "commands after a click");
        context.waitFor(c -> inviteSent(queue).size() == 1, TIMEOUT_TICKS);
        assertEquals(
            List.of("{\"type\":\"invite_sent\",\"waiter\":\"Waiter1\"}"),
            inviteSent(queue),
            "reports to the server");

        // A second click invites again (the player's choice), but is reported only once.
        log.clear();
        click(context, "/p invite Waiter1");
        context.waitFor(
            c -> log.anyContains("Player0 invited Waiter1 to the party!"), TIMEOUT_TICKS);
        context.waitTicks(10);
        assertEquals(
            List.of("/p invite Waiter1", "/p invite Waiter1"),
            ChatRecorder.sent(),
            "commands after two clicks");
        assertEquals(1, inviteSent(queue).size(), "invite_sent reports after two clicks");
        context.takeScreenshot("invite-click");
      } finally {
        GAME_LINES.set(null);
        socket.close();
        context.runOnClient(c -> c.gui.setScreen(null));
        server.runOnServer(s -> MockParty.reset());
      }
    }
  }

  private static void connect(QueueSocket socket) {
    try {
      socket.connect();
    } catch (ApiException e) {
      throw new AssertionError("Could not connect to the fake queue server: " + e.code(), e);
    }
  }

  private static List<String> inviteSent(FakeQueueServer queue) {
    return queue.received().stream().filter(m -> m.contains("\"invite_sent\"")).toList();
  }

  /** Finds the chat button that runs {@code command} and clicks it with the real mouse. */
  private static void click(ClientGameTestContext context, String command) {
    double[] at =
        context.computeOnClient(
            c -> {
              int width = c.getWindow().getGuiScaledWidth();
              int height = c.getWindow().getGuiScaledHeight();
              ChatComponent chat = c.gui.hud.getChat();
              for (int y = height - 1; y >= height / 3; y--) {
                for (int x = 0; x < width; x += 3) {
                  ActiveTextCollector.ClickableStyleFinder finder =
                      new ActiveTextCollector.ClickableStyleFinder(c.font, x, y);
                  chat.captureClickableText(
                      finder,
                      height,
                      c.gui.hud.getGuiTicks(),
                      ChatComponent.DisplayMode.FOREGROUND);
                  Style style = finder.result();
                  if (style != null
                      && style.getClickEvent() instanceof ClickEvent.RunCommand run
                      && run.command().equals(command)) {
                    double scale = c.getWindow().getGuiScale();
                    return new double[] {(x + 0.5) * scale, (y + 0.5) * scale};
                  }
                }
              }
              return null;
            });
    if (at == null) {
      throw new AssertionError("No chat button runs " + command);
    }
    context.getInput().setCursorPos(at[0], at[1]);
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
  }

  private static void assertEquals(Object expected, Object actual, String what) {
    if (!expected.equals(actual)) {
      throw new AssertionError(what + ": expected " + expected + " but was " + actual);
    }
  }
}

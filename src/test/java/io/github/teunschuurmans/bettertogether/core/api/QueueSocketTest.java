package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** The live queue connection with a scripted transport. */
class QueueSocketTest {

  /** Records connects and sent text; each connect answers with the next scripted result. */
  private static final class FakeWs implements WsTransport {
    final List<String> tokens = new ArrayList<>();
    final List<String> sent = new ArrayList<>();
    final List<Object> answers = new ArrayList<>();
    Listener listener;
    boolean closed;

    @Override
    public CompletableFuture<Socket> connect(String url, String token, Listener listener) {
      tokens.add(token);
      this.listener = listener;
      Object answer = answers.isEmpty() ? null : answers.remove(0);
      if (answer instanceof ApiException e) {
        return CompletableFuture.failedFuture(e);
      }
      return CompletableFuture.completedFuture(
          new Socket() {
            @Override
            public void send(String text) {
              sent.add(text);
            }

            @Override
            public void close() {
              closed = true;
            }
          });
    }
  }

  private static final class Tokens implements QueueSocket.TokenSource {
    int logins;

    @Override
    public String token() {
      return "token-" + logins;
    }

    @Override
    public void invalidate() {
      logins++;
    }
  }

  private static final class Recorder implements QueueSocket.Events {
    final List<Object> events = new ArrayList<>();

    @Override
    public void onWelcome(WsModels.Welcome welcome) {
      events.add(welcome);
    }

    @Override
    public void onQueues(WsModels.Queues queues) {
      events.add(queues);
    }

    @Override
    public void onOffers(WsModels.Offers offers) {
      events.add(offers);
    }

    @Override
    public void onInvited(WsModels.Invited invited) {
      events.add(invited);
    }

    @Override
    public void onError(WsModels.Error error) {
      events.add(error);
    }

    @Override
    public void onClosed(QueueSocket.Closed why) {
      events.add(why);
    }
  }

  private final FakeWs ws = new FakeWs();
  private final Tokens tokens = new Tokens();
  private final Recorder recorder = new Recorder();
  private final QueueSocket socket =
      new QueueSocket("http://localhost:8080/", ws, tokens, recorder);

  @Test
  void turnsTheHttpUrlIntoTheWebSocketUrl() {
    assertEquals("ws://localhost:8080/v1/ws", QueueSocket.wsUrl("http://localhost:8080/"));
    assertEquals("wss://bt.example/v1/ws", QueueSocket.wsUrl("https://bt.example"));
  }

  @Test
  void saysHelloAndIsReadyAfterTheWelcome() throws ApiException {
    socket.connect();

    assertEquals(List.of("{\"type\":\"hello\",\"protocolVersion\":1}"), ws.sent);
    assertFalse(socket.isReady());
    assertFalse(socket.send(new WsModels.LeftShaft()));

    ws.listener.onText("{\"type\":\"welcome\",\"protocolVersion\":1,\"paused\":false}");

    assertTrue(socket.isReady());
    assertTrue(socket.send(new WsModels.LeftShaft()));
    assertEquals("{\"type\":\"left_shaft\"}", ws.sent.get(1));
  }

  @Test
  void logsInAgainOnceWhenTheTokenIsRefused() throws ApiException {
    ws.answers.add(new ApiException(401, "unauthorized", "Session expired.", 0));

    socket.connect();

    assertEquals(List.of("token-0", "token-1"), ws.tokens);
  }

  @Test
  void anOfflineServerIsReported() {
    ws.answers.add(ApiException.offline("down", new java.io.IOException("refused")));

    ApiException e = assertThrows(ApiException.class, socket::connect);
    assertTrue(e.isOffline());
  }

  @Test
  void parsesServerMessagesAndIgnoresUnknownOnes() throws ApiException {
    socket.connect();
    ws.listener.onText("{\"type\":\"welcome\",\"protocolVersion\":1,\"paused\":true}");
    ws.listener.onText(
        "{\"type\":\"queues\",\"paused\":false,\"queues\":"
            + "[{\"queue\":\"ONYX\",\"position\":2,\"size\":5,\"status\":\"WAITING\"}]}");
    ws.listener.onText(
        "{\"type\":\"offers\",\"shaftType\":\"VANGUARD\",\"slots\":3,"
            + "\"waiters\":[{\"name\":\"A\",\"invited\":false}]}");
    ws.listener.onText(
        "{\"type\":\"invited\",\"finder\":\"F\",\"shaftType\":\"JADE_1\","
            + "\"expiresAt\":\"2026-12-08T20:31:00Z\"}");
    ws.listener.onText("{\"type\":\"error\",\"error\":\"not_offered\",\"message\":\"no\"}");
    ws.listener.onText("{\"type\":\"teleport\",\"to\":\"spawn\"}");
    ws.listener.onText("not json");

    assertEquals(5, recorder.events.size());
    assertTrue(((WsModels.Welcome) recorder.events.get(0)).paused());
    assertEquals(2, ((WsModels.Queues) recorder.events.get(1)).queues().get(0).position());
    assertEquals(ShaftType.VANGUARD, ((WsModels.Offers) recorder.events.get(2)).shaftType());
    assertEquals(ShaftType.JADE_1, ((WsModels.Invited) recorder.events.get(3)).shaftType());
    assertEquals("not_offered", ((WsModels.Error) recorder.events.get(4)).error());
  }

  @Test
  void tellsWhyTheConnectionClosed() throws ApiException {
    socket.connect();
    ws.listener.onClose(QueueSocket.CLOSE_UPDATE_REQUIRED, "Update required");
    socket.connect();
    ws.listener.onClose(QueueSocket.CLOSE_REPLACED, "elsewhere");
    socket.connect();
    ws.listener.onClose(-1, "reset");
    socket.connect();
    socket.close();
    ws.listener.onClose(1000, "bye");

    assertEquals(
        List.of(
            QueueSocket.Closed.UPDATE_REQUIRED,
            QueueSocket.Closed.REPLACED,
            QueueSocket.Closed.NETWORK,
            QueueSocket.Closed.BY_CLIENT),
        recorder.events);
    assertTrue(ws.closed);
    assertFalse(socket.isReady());
  }

  @Test
  void sightingsCarryTheCorpseCounts() throws ApiException {
    socket.connect();
    ws.listener.onText("{\"type\":\"welcome\",\"protocolVersion\":1,\"paused\":false}");

    socket.send(new WsModels.Sighting(ShaftType.VANGUARD, "m1", Map.of()));

    assertEquals(
        "{\"type\":\"sighting\",\"shaftType\":\"VANGUARD\",\"server\":\"m1\",\"corpses\":{}}",
        ws.sent.get(1));
  }
}

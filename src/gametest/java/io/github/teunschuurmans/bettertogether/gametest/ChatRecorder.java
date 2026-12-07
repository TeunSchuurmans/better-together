package io.github.teunschuurmans.bettertogether.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Everything the test client sends to the mock server as chat or as a command. The mod may never
 * send anything by itself, so most tests expect this to stay empty. Filled by a test-only mixin on
 * the server's packet handler.
 */
public final class ChatRecorder {
  private static final List<String> SENT = new CopyOnWriteArrayList<>();

  private ChatRecorder() {}

  /** Called by the mixin for each chat message or command the server receives. */
  public static void record(String text) {
    SENT.add(text);
  }

  /** What the client sent since the last {@link #clear()}: commands start with a slash. */
  public static List<String> sent() {
    return List.copyOf(SENT);
  }

  public static void clear() {
    SENT.clear();
  }
}

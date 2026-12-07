package io.github.teunschuurmans.bettertogether.gametest;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Everything the test client sends to the mock server as chat or as a command. The mod may never
 * send anything by itself, so most tests expect this to stay empty. Filled by a test-only mixin on
 * the server's packet handler.
 */
public final class ChatRecorder {
  private static final List<String> SENT = new CopyOnWriteArrayList<>();
  private static final Set<Object> SEEN =
      Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

  private ChatRecorder() {}

  /**
   * Called by the mixin for each chat or command packet the server receives. The server may handle
   * the same packet on the network thread and again on the server thread; each packet counts once.
   */
  public static void record(Object packet, String text) {
    if (SEEN.add(packet)) {
      SENT.add(text);
    }
  }

  /** What the client sent since the last {@link #clear()}: commands start with a slash. */
  public static List<String> sent() {
    return List.copyOf(SENT);
  }

  public static void clear() {
    SENT.clear();
    SEEN.clear();
  }
}

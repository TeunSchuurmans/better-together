package io.github.teunschuurmans.bettertogether.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Loads the captured Hypixel fixtures from {@code src/test/resources/fixtures}, the same files the
 * unit tests use, so the mock server shows exactly what real Hypixel showed.
 */
final class Fixtures {
  private Fixtures() {}

  /** The lines of a fixture, for example {@code scoreboard/onyx-1.txt}. */
  static List<String> lines(String name) {
    String path = "fixtures/" + name;
    try (InputStream in = Fixtures.class.getClassLoader().getResourceAsStream(path)) {
      if (in == null) {
        throw new IllegalStateException("Fixture not found: " + path);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read fixture " + path, e);
    }
  }
}

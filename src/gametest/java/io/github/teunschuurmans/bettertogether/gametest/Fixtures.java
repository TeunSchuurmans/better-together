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
    return read("fixtures/" + name).lines().toList();
  }

  /** A contract example from {@code src/test/resources/contract}, for example an error body. */
  static String contract(String name) {
    return read("contract/" + name);
  }

  private static String read(String path) {
    try (InputStream in = Fixtures.class.getClassLoader().getResourceAsStream(path)) {
      if (in == null) {
        throw new IllegalStateException("Test resource not found: " + path);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + path, e);
    }
  }
}

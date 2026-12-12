package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ServerAddressTest {

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "   ",
        "not a url",
        "localhost:8080",
        "ftp://example.com",
        "file:///etc/passwd",
        "javascript:alert(1)",
        "http://user:pass@example.com",
        "https://example.com/?x=1",
        "https://example.com/#x",
        "https://"
      })
  void fallsBackToTheOfficialServer(String override) {
    assertEquals(ServerAddress.DEFAULT, ServerAddress.resolve(override));
  }

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({
    "http://localhost:9000, http://localhost:9000",
    "' https://test.example.com/ ', https://test.example.com",
    "HTTPS://test.example.com:8443/api, HTTPS://test.example.com:8443/api"
  })
  void acceptsAnHttpOverride(String override, String expected) {
    assertEquals(expected, ServerAddress.resolve(override));
  }

  @Test
  void theOfficialServerIsThePublicHttpsServer() {
    assertEquals("https://api.better-together-sb-mod.com", ServerAddress.DEFAULT);
    assertEquals(
        "wss://api.better-together-sb-mod.com/v1/ws", QueueSocket.wsUrl(ServerAddress.DEFAULT));
  }

  @Test
  void usesTheOfficialServerWithoutTheProperty() {
    String old = System.clearProperty(ServerAddress.PROPERTY);
    try {
      assertEquals(ServerAddress.DEFAULT, ServerAddress.current());
      assertFalse(ServerAddress.overridden());
    } finally {
      if (old != null) {
        System.setProperty(ServerAddress.PROPERTY, old);
      }
    }
  }
}

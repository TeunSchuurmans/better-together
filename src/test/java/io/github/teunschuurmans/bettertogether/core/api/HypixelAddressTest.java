package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HypixelAddressTest {

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({
    "hypixel.net, true",
    "mc.hypixel.net, true",
    "MC.Hypixel.NET:25565, true",
    "alpha.hypixel.net, true",
    "notHypixel.net, false",
    "hypixel.net.evil.com, false",
    "localhost, false",
    "'', false"
  })
  void recognisesHypixel(String address, boolean expected) {
    assertEquals(expected, HypixelAddress.matches(address));
  }
}

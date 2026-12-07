package io.github.teunschuurmans.bettertogether.core.api;

import java.util.Locale;

/** Recognises Hypixel's server address; the mod only logs in to Better Together there. */
public final class HypixelAddress {
  private HypixelAddress() {}

  /** True for {@code hypixel.net} and its subdomains, with or without a port. */
  public static boolean matches(String address) {
    if (address == null) {
      return false;
    }
    String host = address.toLowerCase(Locale.ROOT).trim();
    if (host.endsWith(".")) {
      host = host.substring(0, host.length() - 1);
    }
    int colon = host.lastIndexOf(':');
    if (colon >= 0) {
      host = host.substring(0, colon);
    }
    return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
  }
}

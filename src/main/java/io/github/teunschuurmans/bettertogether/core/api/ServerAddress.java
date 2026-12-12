package io.github.teunschuurmans.bettertogether.core.api;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * The Better Together server the mod talks to. Players can't change it: a settings box for it would
 * let a scammer talk someone into sending their login to a fake server. Developers can point a test
 * build elsewhere with the JVM option {@code -Dbettertogether.serverUrl=<url>}.
 */
public final class ServerAddress {
  /**
   * The official server. Until the public server exists (M5) this is a local {@code docker compose}
   * stack.
   */
  public static final String DEFAULT = "http://localhost:8080";

  /** JVM system property for the developer-only override. */
  public static final String PROPERTY = "bettertogether.serverUrl";

  private ServerAddress() {}

  /** The server from the JVM system property, or {@link #DEFAULT}. */
  public static String current() {
    return resolve(System.getProperty(PROPERTY));
  }

  /** True when {@link #current()} is not the official server. */
  public static boolean overridden() {
    return !current().equals(DEFAULT);
  }

  /**
   * The override when it is a plain http(s) URL with a host, else {@link #DEFAULT}. A trailing
   * slash is dropped.
   */
  public static String resolve(String override) {
    if (override == null || override.isBlank()) {
      return DEFAULT;
    }
    String url = override.trim();
    try {
      URI uri = new URI(url);
      String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
      if (!(scheme.equals("http") || scheme.equals("https"))
          || uri.getHost() == null
          || uri.getUserInfo() != null
          || uri.getQuery() != null
          || uri.getFragment() != null) {
        return DEFAULT;
      }
    } catch (URISyntaxException e) {
      return DEFAULT;
    }
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
  }
}

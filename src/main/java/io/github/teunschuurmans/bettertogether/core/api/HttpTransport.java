package io.github.teunschuurmans.bettertogether.core.api;

import java.io.IOException;

/** Sends one JSON request. Kept as an interface so the API client is testable without a server. */
public interface HttpTransport {

  /** A raw response. {@code retryAfter} is the header value, or null. */
  record Response(int status, String body, String retryAfter) {}

  /**
   * Sends a request.
   *
   * @param method HTTP method
   * @param url full URL
   * @param jsonBody body, or null for none
   * @param bearerToken Better Together session token, or null
   * @throws IOException when the server cannot be reached
   */
  Response send(String method, String url, String jsonBody, String bearerToken)
      throws IOException, InterruptedException;
}

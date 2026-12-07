package io.github.teunschuurmans.bettertogether.core.api;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Scripted {@link HttpTransport}: answers in order and records what was sent. */
final class FakeTransport implements HttpTransport {
  record Sent(String method, String url, String body, String token) {}

  final List<Sent> sent = new ArrayList<>();
  private final Deque<Object> answers = new ArrayDeque<>();

  FakeTransport answer(int status, String body) {
    answers.add(new Response(status, body, null));
    return this;
  }

  FakeTransport answer(int status, String body, String retryAfter) {
    answers.add(new Response(status, body, retryAfter));
    return this;
  }

  FakeTransport fail() {
    answers.add(new java.io.IOException("connection refused"));
    return this;
  }

  @Override
  public Response send(String method, String url, String jsonBody, String bearerToken)
      throws java.io.IOException {
    sent.add(new Sent(method, url, jsonBody, bearerToken));
    Object next = answers.poll();
    if (next == null) {
      throw new AssertionError("Unexpected request " + method + " " + url);
    }
    if (next instanceof java.io.IOException e) {
      throw e;
    }
    return (Response) next;
  }
}

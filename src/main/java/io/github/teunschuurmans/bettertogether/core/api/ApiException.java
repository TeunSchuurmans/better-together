package io.github.teunschuurmans.bettertogether.core.api;

/** An API call failed. {@link #code()} is the contract's error code, or a local one. */
public final class ApiException extends Exception {
  private static final long serialVersionUID = 1L;

  /** Local code: the server could not be reached or answered something unreadable. */
  public static final String OFFLINE = "offline";

  private final int status;
  private final String code;
  private final long retryAfterSeconds;

  public ApiException(int status, String code, String message, long retryAfterSeconds) {
    super(message);
    this.status = status;
    this.code = code;
    this.retryAfterSeconds = retryAfterSeconds;
  }

  static ApiException offline(String message, Throwable cause) {
    ApiException e = new ApiException(0, OFFLINE, message, 0);
    e.initCause(cause);
    return e;
  }

  /** HTTP status, or 0 when the server could not be reached. */
  public int status() {
    return status;
  }

  public String code() {
    return code;
  }

  /** Seconds to wait from a {@code Retry-After} header, or 0. */
  public long retryAfterSeconds() {
    return retryAfterSeconds;
  }

  public boolean isUpdateRequired() {
    return "update_required".equals(code);
  }

  public boolean isOffline() {
    return OFFLINE.equals(code) || "mojang_unavailable".equals(code) || status >= 500;
  }
}

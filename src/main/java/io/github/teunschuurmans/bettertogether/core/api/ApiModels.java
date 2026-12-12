package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import java.util.Map;

/**
 * Request and response bodies of the Better Together API, protocol version {@link
 * #PROTOCOL_VERSION}. The source of truth is api/openapi.yaml in the server repo; contract tests
 * parse the server's example files so a mismatch fails CI. Unknown fields are ignored.
 */
public final class ApiModels {
  /** The API protocol version this mod speaks. Not the mod's release version. */
  public static final int PROTOCOL_VERSION = 1;

  private ApiModels() {}

  /** Body of {@code POST /v1/auth/challenge}. */
  public record ChallengeRequest(int protocolVersion) {}

  /** A one-use serverId for Minecraft's joinServer call. */
  public record ChallengeResponse(String serverId, String expiresAt) {}

  /** Body of {@code POST /v1/auth/login}. Holds no Minecraft token. */
  public record LoginRequest(int protocolVersion, String username, String serverId) {}

  /** A Better Together session. The token is kept in memory only and never logged. */
  public record LoginResponse(String token, String expiresAt, Player player) {
    @Override
    public String toString() {
      return "LoginResponse[token=<hidden>, expiresAt=" + expiresAt + ", player=" + player + "]";
    }
  }

  /** A logged-in player. {@code uuid} is the dashed Minecraft UUID. */
  public record Player(String uuid, String name) {}

  /**
   * One waiter request: a category, its shaft types and, for gem/ore only, minimum corpse counts. A
   * missing corpse type means "any".
   */
  /**
   * One request. {@code usePoints} is left out (null) when on, the server's default, and false when
   * the player unticked "Use points" for these queues.
   */
  public record Registration(
      ShaftCategory category,
      List<ShaftType> shaftTypes,
      Map<CorpseType, Integer> minCorpses,
      Boolean usePoints) {
    public Registration(
        ShaftCategory category, List<ShaftType> shaftTypes, Map<CorpseType, Integer> minCorpses) {
      this(category, shaftTypes, minCorpses, null);
    }

    /** Whether points count in these queues; on unless the server says false. */
    public boolean pointsOn() {
      return !Boolean.FALSE.equals(usePoints);
    }
  }

  /** Body of {@code GET} and {@code PUT /v1/registrations}. */
  public record RegistrationList(List<Registration> registrations) {}

  /** The API's error body. {@code error} is a fixed code; {@code message} is for the player. */
  public record ErrorResponse(String error, String message) {}
}

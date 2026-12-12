package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import java.util.Map;

/**
 * Messages on the live queue WebSocket ({@code /v1/ws}). The source of truth is api/schemas/ws.json
 * in the server repo; contract tests parse the server's ws-*.json examples. Unknown fields and
 * unknown message types are ignored.
 */
public final class WsModels {
  private WsModels() {}

  // Client to server.

  public record Hello(String type, int protocolVersion) {
    public Hello(int protocolVersion) {
      this("hello", protocolVersion);
    }
  }

  public record SetPaused(String type, boolean paused) {
    public SetPaused(boolean paused) {
      this("set_paused", paused);
    }
  }

  /** The player entered a shaft, or its corpse counts went up. Sent by the mod, read-only data. */
  public record Sighting(
      String type, ShaftType shaftType, String server, Map<CorpseType, Integer> corpses) {
    public Sighting(ShaftType shaftType, String server, Map<CorpseType, Integer> corpses) {
      this("sighting", shaftType, server, corpses);
    }
  }

  public record LeftShaft(String type) {
    public LeftShaft() {
      this("left_shaft");
    }
  }

  /** The player themselves ran {@code /p invite <waiter>}; the mod never sends it. */
  public record InviteSent(String type, String waiter) {
    public InviteSent(String waiter) {
      this("invite_sent", waiter);
    }
  }

  /** The mod read Hypixel's party invite line from this finder in chat. */
  public record InviteSeen(String type, String finder) {
    public InviteSeen(String finder) {
      this("invite_seen", finder);
    }
  }

  /** The mod read Hypixel's line that the player joined this finder's party. */
  public record PartyJoined(String type, String finder) {
    public PartyJoined(String finder) {
      this("party_joined", finder);
    }
  }

  /** The finder's mod read Hypixel's line that this waiter joined the player's party. */
  public record MemberJoined(String type, String waiter) {
    public MemberJoined(String waiter) {
      this("member_joined", waiter);
    }
  }

  // Server to client.

  /** {@code points} is the player's balance, null from a server without points. */
  public record Welcome(String type, int protocolVersion, boolean paused, Integer points) {
    public Welcome(String type, int protocolVersion, boolean paused) {
      this(type, protocolVersion, paused, null);
    }
  }

  /** One queue as the HUD shows it. {@code position} is null while paused. */
  public record QueueEntry(String queue, Integer position, int size, String status) {}

  public record Queues(String type, boolean paused, Integer points, List<QueueEntry> queues) {
    public Queues(String type, boolean paused, List<QueueEntry> queues) {
      this(type, paused, null, queues);
    }
  }

  public record OfferedWaiter(String name, boolean invited) {}

  /** The waiters the finder may invite for the shaft they are in. */
  public record Offers(String type, ShaftType shaftType, int slots, List<OfferedWaiter> waiters) {}

  /** A finder invited the player; they accept with Hypixel's own prompt. */
  public record Invited(String type, String finder, ShaftType shaftType, String expiresAt) {}

  public record Error(String type, String error, String message) {}
}

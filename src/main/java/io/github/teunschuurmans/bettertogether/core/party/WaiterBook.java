package io.github.teunschuurmans.bettertogether.core.party;

import io.github.teunschuurmans.bettertogether.core.api.WsModels;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * The waiter's side of an invite (US-13, US-14): tells the player a finder is inviting them, then
 * reports to the live queue when Hypixel's invite line showed up ({@code invite_seen}) and when
 * they joined the party ({@code party_joined}). The player accepts with Hypixel's own prompt; the
 * mod only reads chat.
 *
 * <p>Hypixel's line can arrive before the server's {@code invited} message, so lines from the last
 * {@link #REMEMBER_MS} are kept and matched when it comes.
 */
public final class WaiterBook {
  /** How long an invite or a party line is kept: Hypixel's 60 s plus a margin. */
  static final long REMEMBER_MS = 70_000;

  private final LongSupplier clock;

  /** Finder (lower case) to when the server's invite ends here. */
  private final Map<String, Long> invites = new HashMap<>();

  /** Finder (lower case) to when Hypixel's invite line was read. */
  private final Map<String, Long> seenLines = new HashMap<>();

  /** Finder (lower case) to when the player joined their party. */
  private final Map<String, Long> joinedLines = new HashMap<>();

  private final Set<String> seenReported = new HashSet<>();

  public WaiterBook(LongSupplier clock) {
    this.clock = clock;
  }

  /** The heads-up line for the player. */
  public static ChatLine headsUp(WsModels.Invited invited) {
    return ChatLine.success()
        .value(invited.finder())
        .text(" found your ")
        .value(invited.shaftType().displayName())
        .text(" shaft and is inviting you. Accept Hypixel's party invite within 60 seconds.")
        .build();
  }

  /** The server says a finder invites the player; returns the reports already due. */
  public List<Object> onInvited(WsModels.Invited invited) {
    prune();
    String finder = key(invited.finder());
    invites.put(finder, clock.getAsLong() + REMEMBER_MS);
    seenReported.remove(finder);
    List<Object> reports = new ArrayList<>();
    if (seenLines.containsKey(finder) || joinedLines.containsKey(finder)) {
      reports.add(seen(finder, invited.finder()));
    }
    if (joinedLines.remove(finder) != null) {
      reports.add(joined(finder, invited.finder()));
    }
    return reports;
  }

  /** A chat line from Hypixel; returns the reports it makes due. */
  public List<Object> onChat(String message) {
    prune();
    long now = clock.getAsLong();
    List<Object> reports = new ArrayList<>();
    PartyChat.invitedBy(message)
        .ifPresent(
            finder -> {
              String key = key(finder);
              if (invites.containsKey(key)) {
                if (!seenReported.contains(key)) {
                  reports.add(seen(key, finder));
                }
              } else {
                seenLines.put(key, now);
              }
            });
    PartyChat.joinedPartyOf(message)
        .ifPresent(
            finder -> {
              String key = key(finder);
              if (invites.containsKey(key)) {
                if (!seenReported.contains(key)) {
                  reports.add(seen(key, finder));
                }
                reports.add(joined(key, finder));
              } else {
                joinedLines.put(key, now);
              }
            });
    return reports;
  }

  private WsModels.InviteSeen seen(String key, String finder) {
    seenReported.add(key);
    seenLines.remove(key);
    return new WsModels.InviteSeen(finder);
  }

  private WsModels.PartyJoined joined(String key, String finder) {
    invites.remove(key);
    seenReported.remove(key);
    return new WsModels.PartyJoined(finder);
  }

  private void prune() {
    long now = clock.getAsLong();
    invites.values().removeIf(until -> until < now);
    seenReported.retainAll(invites.keySet());
    for (Map<String, Long> lines : List.of(seenLines, joinedLines)) {
      for (Iterator<Long> it = lines.values().iterator(); it.hasNext(); ) {
        if (it.next() + REMEMBER_MS < now) {
          it.remove();
        }
      }
    }
  }

  private static String key(String name) {
    return name.toLowerCase(Locale.ROOT);
  }
}

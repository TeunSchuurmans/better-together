package io.github.teunschuurmans.bettertogether.core.party;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Hypixel's party lines from chat the player already received; read-only, it never sends
 * anything. Rank prefixes such as {@code [MVP+]} are skipped. The formats are written from memory
 * and still need checking against lines captured in game.
 */
public final class PartyChat {
  private static final String RANK = "(?:\\[[^\\]]+\\] )?";
  private static final String NAME = "(\\w{1,16})";

  /** {@code [MVP+] Finder invited [VIP] Waiter to the party! They have 60 seconds to accept.} */
  private static final Pattern INVITED =
      Pattern.compile(
          "^"
              + RANK
              + NAME
              + " invited "
              + RANK
              + NAME
              + " to the party! They have 60 seconds to accept\\.$");

  /** A party invite the player saw: {@code inviter} invited {@code invitee}. */
  public record Invite(String inviter, String invitee) {}

  private PartyChat() {}

  /** Someone invited someone, as Hypixel confirms to the party leader. */
  public static Optional<Invite> invite(String message) {
    for (String line : FormattingCodes.strip(message).split("\n")) {
      Matcher matcher = INVITED.matcher(line.strip());
      if (matcher.matches()) {
        return Optional.of(new Invite(matcher.group(1), matcher.group(2)));
      }
    }
    return Optional.empty();
  }
}

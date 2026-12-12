package io.github.teunschuurmans.bettertogether.core.party;

import io.github.teunschuurmans.bettertogether.core.text.FormattingCodes;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Hypixel's party lines from chat the player already received; read-only, it never sends
 * anything. Rank prefixes such as {@code [MVP+]} are skipped. The formats match lines captured in
 * game (2026-12-12, see PartyChatTest).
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

  /** {@code [MVP+] Finder has invited you to join their party!} */
  private static final Pattern INVITED_YOU =
      Pattern.compile("^" + RANK + NAME + " has invited you to join their party!$");

  /** {@code You have joined [MVP+] Finder's party!} */
  private static final Pattern YOU_JOINED =
      Pattern.compile("^You have joined " + RANK + NAME + "'s? party!$");

  /** {@code [VIP] Waiter joined the party.}, as the party leader sees it. */
  private static final Pattern MEMBER_JOINED =
      Pattern.compile("^" + RANK + NAME + " joined the party\\.$");

  /** A party invite the player saw: {@code inviter} invited {@code invitee}. */
  public record Invite(String inviter, String invitee) {}

  private PartyChat() {}

  /** Someone invited someone, as Hypixel confirms to the party leader. */
  public static Optional<Invite> invite(String message) {
    Matcher matcher = find(INVITED, message);
    return matcher == null
        ? Optional.empty()
        : Optional.of(new Invite(matcher.group(1), matcher.group(2)));
  }

  /** The player who invited this player, from Hypixel's invite line. */
  public static Optional<String> invitedBy(String message) {
    Matcher matcher = find(INVITED_YOU, message);
    return matcher == null ? Optional.empty() : Optional.of(matcher.group(1));
  }

  /** The leader of the party this player just joined. */
  public static Optional<String> joinedPartyOf(String message) {
    Matcher matcher = find(YOU_JOINED, message);
    return matcher == null ? Optional.empty() : Optional.of(matcher.group(1));
  }

  /** The player who just joined this player's party, as Hypixel tells the leader. */
  public static Optional<String> memberJoined(String message) {
    Matcher matcher = find(MEMBER_JOINED, message);
    return matcher == null ? Optional.empty() : Optional.of(matcher.group(1));
  }

  // Hypixel wraps party lines in separator lines; look at each line on its own.
  private static Matcher find(Pattern pattern, String message) {
    for (String line : FormattingCodes.strip(message).split("\n")) {
      Matcher matcher = pattern.matcher(line.strip());
      if (matcher.matches()) {
        return matcher;
      }
    }
    return null;
  }
}

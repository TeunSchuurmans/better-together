package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The finder's side of an invite (US-11, US-12): shows the waiters the server offers as a chat line
 * with one {@code [Invite]} button each, and notices when the player invited one of them. The
 * button runs {@code /p invite <name>} only when the player clicks it; the mod never sends it.
 */
public final class OfferBook {
  /** {@code /p invite Name}, {@code /party invite Name} or the short {@code /p Name}. */
  private static final Pattern INVITE_COMMAND =
      Pattern.compile(
          "^/?(?:p|party)\\s+(?:invite\\s+)?(\\w{1,16})\\s*$", Pattern.CASE_INSENSITIVE);

  private static final Set<String> PARTY_SUBCOMMANDS =
      Set.of(
          "accept",
          "chat",
          "disband",
          "kick",
          "leave",
          "list",
          "promote",
          "transfer",
          "warp",
          "invite",
          "settings",
          "poll",
          "mute",
          "private",
          "kickoffline");

  private WsModels.Offers offers;
  private final Set<String> shown = new HashSet<>();
  private final Set<String> reported = new HashSet<>();
  // Waiters this player invited through the mod, until Hypixel says they joined. Kept when the
  // player leaves the shaft: a waiter may join a moment later.
  private final Map<String, String> awaitingJoin = new HashMap<>();

  /**
   * Keeps the latest offers and returns a chat line when there is a waiter the player has not seen
   * offered yet; null otherwise, so the chat is not repeated every two seconds.
   */
  public ChatLine onOffers(WsModels.Offers update) {
    offers = update;
    update.waiters().stream()
        .filter(WsModels.OfferedWaiter::invited)
        .forEach(waiter -> awaitingJoin.put(key(waiter.name()), waiter.name()));
    List<WsModels.OfferedWaiter> open =
        update.waiters().stream().filter(waiter -> !waiter.invited()).toList();
    boolean news = false;
    for (WsModels.OfferedWaiter waiter : open) {
      news |= shown.add(key(waiter.name()));
    }
    if (!news) {
      return null;
    }
    ChatLine.Builder line =
        ChatLine.info()
            .text("Waiting for your ")
            .value(update.shaftType().displayName())
            .text(open.size() == 1 ? " shaft: " : " shaft (" + open.size() + "): ");
    for (WsModels.OfferedWaiter waiter : open) {
      line.value(waiter.name())
          .text(" ")
          .button(
              "Invite",
              "/p invite " + waiter.name(),
              "Click to run /p invite " + waiter.name() + " yourself.")
          .text(" ");
    }
    return line.build();
  }

  /** The player left the shaft: the offers end and a new shaft may offer the same people again. */
  public void clear() {
    offers = null;
    shown.clear();
    reported.clear();
  }

  /** The waiter a typed command invites, when it is an offered waiter not reported yet. */
  public Optional<WsModels.InviteSent> onCommand(String command) {
    Matcher matcher = INVITE_COMMAND.matcher(command.strip());
    if (!matcher.matches() || PARTY_SUBCOMMANDS.contains(key(matcher.group(1)))) {
      return Optional.empty();
    }
    return report(matcher.group(1));
  }

  /** The waiter Hypixel says the player invited, when it is an offered waiter not reported yet. */
  public Optional<WsModels.InviteSent> onInviteConfirmed(String invitee) {
    return report(invitee);
  }

  /**
   * The waiter Hypixel says joined the player's party, when the player invited them through the
   * mod: the server pays points only once both mods report the join.
   */
  public Optional<WsModels.MemberJoined> onMemberJoined(String name) {
    return Optional.ofNullable(awaitingJoin.remove(key(name))).map(WsModels.MemberJoined::new);
  }

  private Optional<WsModels.InviteSent> report(String name) {
    if (offers == null) {
      return Optional.empty();
    }
    for (WsModels.OfferedWaiter waiter : offers.waiters()) {
      if (key(waiter.name()).equals(key(name)) && !waiter.invited() && reported.add(key(name))) {
        awaitingJoin.put(key(name), waiter.name());
        return Optional.of(new WsModels.InviteSent(waiter.name()));
      }
    }
    return Optional.empty();
  }

  private static String key(String name) {
    return name.toLowerCase(Locale.ROOT);
  }
}

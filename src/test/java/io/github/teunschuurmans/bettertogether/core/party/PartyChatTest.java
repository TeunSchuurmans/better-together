package io.github.teunschuurmans.bettertogether.core.party;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Party lines are read with or without ranks, colours and separator lines. */
class PartyChatTest {
  @Test
  void readsAnInviteWithRanksAndSeparators() {
    String message =
        "§9§m-----------------------------\n"
            + "§b[MVP§c+§b] Finder §einvited §a[VIP] Waiter_1 §eto the party! They have §c60"
            + " §eseconds to accept.\n"
            + "§9§m-----------------------------";
    assertEquals(
        Optional.of(new PartyChat.Invite("Finder", "Waiter_1")), PartyChat.invite(message));
  }

  @Test
  void readsTheMockServersLine() {
    assertEquals(
        Optional.of(new PartyChat.Invite("Player0", "Bot")),
        PartyChat.invite("Player0 invited Bot to the party! They have 60 seconds to accept."));
  }

  @Test
  void ignoresOtherChat() {
    assertEquals(Optional.empty(), PartyChat.invite("Finder: I invited Waiter to the party!"));
  }

  @Test
  void readsWhoInvitedThePlayer() {
    String message =
        "§9§m-----\n§b[MVP§c+§b] Finder §ehas invited you to join their party!\n"
            + "§eYou have §c60 §eseconds to accept. §6Click here to join!\n§9§m-----";
    assertEquals(Optional.of("Finder"), PartyChat.invitedBy(message));
    assertEquals(
        Optional.of("Player0"),
        PartyChat.invitedBy("Player0 has invited you to join their party!"));
  }

  @Test
  void readsWhosePartyThePlayerJoined() {
    assertEquals(
        Optional.of("Finder"), PartyChat.joinedPartyOf("You have joined [MVP+] Finder's party!"));
    assertEquals(Optional.of("Bot"), PartyChat.joinedPartyOf("You have joined Bot's party!"));
    assertEquals(Optional.empty(), PartyChat.joinedPartyOf("Finder joined the party."));
  }
}

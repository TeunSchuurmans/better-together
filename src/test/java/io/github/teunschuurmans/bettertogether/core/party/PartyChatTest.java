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

  // Lines captured in game by Teun on 2026-12-08..12, with Hypixel's separator lines.
  private static final String SEPARATOR = "-----------------------------------------------------";

  @Test
  void readsCapturedInviteConfirmation() {
    String message =
        SEPARATOR
            + "\n[MVP+] Schuurtj3 invited [VIP] LefioNNN to the party! They have 60 seconds to"
            + " accept.\n"
            + SEPARATOR;
    assertEquals(
        Optional.of(new PartyChat.Invite("Schuurtj3", "LefioNNN")), PartyChat.invite(message));
  }

  @Test
  void readsCapturedInviteFromSomeoneElse() {
    String message =
        SEPARATOR
            + "\n[VIP] NotSam1rt7h has invited you to join their party!\n"
            + "You have 60 seconds to accept. Click here to join!\n"
            + SEPARATOR;
    assertEquals(Optional.of("NotSam1rt7h"), PartyChat.invitedBy(message));
  }

  @Test
  void readsCapturedJoin() {
    String message = SEPARATOR + "\nYou have joined [VIP] NotSam1rt7h's party!\n" + SEPARATOR;
    assertEquals(Optional.of("NotSam1rt7h"), PartyChat.joinedPartyOf(message));
  }

  @Test
  void readsCapturedMemberJoin() {
    // Captured 2026-12-12 as the party leader; the player's name is replaced.
    String message = SEPARATOR + "\n[VIP] Waiter_1 joined the party.\n" + SEPARATOR;
    assertEquals(Optional.of("Waiter_1"), PartyChat.memberJoined(message));
    assertEquals(Optional.of("Bot"), PartyChat.memberJoined("Bot joined the party."));
    assertEquals(Optional.empty(), PartyChat.memberJoined("Bot: Waiter_1 joined the party."));
  }
}

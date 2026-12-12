package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The finder sees each offered waiter once with a button, and their own invite is noticed. */
class OfferBookTest {
  private final OfferBook book = new OfferBook();

  private static WsModels.Offers offers(WsModels.OfferedWaiter... waiters) {
    return new WsModels.Offers("offers", ShaftType.VANGUARD, 3, List.of(waiters));
  }

  private static WsModels.OfferedWaiter open(String name) {
    return new WsModels.OfferedWaiter(name, false);
  }

  @Test
  void showsOneButtonPerWaiterThatRunsOnlyOnClick() {
    ChatLine line = book.onOffers(offers(open("Alice"), new WsModels.OfferedWaiter("Bob", true)));

    List<ChatLine.Part> buttons =
        line.parts().stream().filter(part -> part.command() != null).toList();
    assertEquals(1, buttons.size());
    assertEquals("[Invite]", buttons.getFirst().text());
    assertEquals("/p invite Alice", buttons.getFirst().command());
    assertTrue(line.plain().startsWith("Waiting for your Vanguard shaft: Alice [Invite]"));
  }

  @Test
  void repeatsTheLineOnlyForNewWaiters() {
    book.onOffers(offers(open("Alice")));
    assertNull(book.onOffers(offers(open("Alice"))));
    assertTrue(book.onOffers(offers(open("Alice"), open("Carol"))).plain().contains("Carol"));
    assertNull(book.onOffers(offers()));
  }

  @Test
  void noticesTheInviteCommandForAnOfferedWaiterOnce() {
    book.onOffers(offers(open("Alice")));

    assertEquals(Optional.of(new WsModels.InviteSent("Alice")), book.onCommand("p invite alice"));
    assertEquals(Optional.empty(), book.onCommand("p invite Alice"), "reported once");
  }

  @Test
  void acceptsTheShortAndLongPartyCommands() {
    book.onOffers(offers(open("Alice"), open("Bob"), open("Carol")));

    assertTrue(book.onCommand("p Alice").isPresent());
    assertTrue(book.onCommand("/party invite Bob").isPresent());
    assertTrue(book.onCommand("party Carol").isPresent());
  }

  @Test
  void ignoresOtherCommandsAndStrangers() {
    book.onOffers(offers(open("Alice")));

    assertEquals(Optional.empty(), book.onCommand("p invite Mallory"));
    assertEquals(Optional.empty(), book.onCommand("p list"));
    assertEquals(Optional.empty(), book.onCommand("msg Alice hi"));
    assertEquals(Optional.empty(), book.onCommand("p invite"));
  }

  @Test
  void noticesHypixelsConfirmationForAClickedInvite() {
    book.onOffers(offers(open("Alice")));

    assertEquals(Optional.of(new WsModels.InviteSent("Alice")), book.onInviteConfirmed("Alice"));
  }

  @Test
  void forgetsOffersOnLeavingTheShaft() {
    book.onOffers(offers(open("Alice")));
    book.clear();

    assertEquals(Optional.empty(), book.onCommand("p invite Alice"));
    assertTrue(book.onOffers(offers(open("Alice"))) != null);
  }

  @Test
  void reportsTheJoinOfAWaiterThePlayerInvitedOnce() {
    book.onOffers(offers(open("Alice")));
    book.onCommand("p invite Alice");
    book.clear();

    assertEquals(Optional.of(new WsModels.MemberJoined("Alice")), book.onMemberJoined("alice"));
    assertEquals(Optional.empty(), book.onMemberJoined("Alice"));
  }

  @Test
  void reportsTheJoinOfAWaiterTheServerMarkedInvited() {
    book.onOffers(offers(new WsModels.OfferedWaiter("Bob", true)));

    assertEquals(Optional.of(new WsModels.MemberJoined("Bob")), book.onMemberJoined("Bob"));
  }

  @Test
  void ignoresJoinsOfPlayersNotInvitedThroughTheMod() {
    book.onOffers(offers(open("Alice")));

    assertEquals(Optional.empty(), book.onMemberJoined("Alice"));
    assertEquals(Optional.empty(), book.onMemberJoined("Stranger"));
  }
}

package io.github.teunschuurmans.bettertogether.core.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.api.WsModels;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The waiter's mod reports a seen invite and a joined party, whatever order the lines come in. */
class WaiterBookTest {
  private static final String INVITE_LINE = "[MVP+] Finder has invited you to join their party!";
  private static final String JOINED_LINE = "You have joined [MVP+] Finder's party!";

  private long now = 1_000_000;
  private final WaiterBook book = new WaiterBook(() -> now);

  private static WsModels.Invited invited() {
    return new WsModels.Invited("invited", "Finder", ShaftType.JADE_1, "2026-12-08T21:00:00Z");
  }

  @Test
  void reportsSeenThenJoined() {
    assertEquals(List.of(), book.onInvited(invited()));
    assertEquals(List.of(new WsModels.InviteSeen("Finder")), book.onChat(INVITE_LINE));
    assertEquals(List.of(), book.onChat(INVITE_LINE), "seen once");
    assertEquals(List.of(new WsModels.PartyJoined("Finder")), book.onChat(JOINED_LINE));
  }

  @Test
  void matchesAHypixelLineThatCameFirst() {
    assertEquals(List.of(), book.onChat(INVITE_LINE));
    assertEquals(List.of(new WsModels.InviteSeen("Finder")), book.onInvited(invited()));
  }

  @Test
  void joiningCountsAsSeenToo() {
    book.onInvited(invited());
    assertEquals(
        List.of(new WsModels.InviteSeen("Finder"), new WsModels.PartyJoined("Finder")),
        book.onChat(JOINED_LINE));
  }

  @Test
  void aJoinBeforeTheServersMessageIsReportedWhenItComes() {
    book.onChat(JOINED_LINE);
    assertEquals(
        List.of(new WsModels.InviteSeen("Finder"), new WsModels.PartyJoined("Finder")),
        book.onInvited(invited()));
  }

  @Test
  void ignoresInvitesFromOthersAndOldLines() {
    book.onInvited(invited());
    assertEquals(List.of(), book.onChat("Stranger has invited you to join their party!"));

    book.onChat("Late has invited you to join their party!");
    now += WaiterBook.REMEMBER_MS + 1;
    assertEquals(
        List.of(),
        book.onInvited(
            new WsModels.Invited("invited", "Late", ShaftType.VANGUARD, "2026-12-08T21:00:00Z")));
    assertEquals(List.of(), book.onChat(JOINED_LINE), "Finder's invite ended too");
  }

  @Test
  void headsUpNamesTheFinderAndShaft() {
    String text = WaiterBook.headsUp(invited()).plain();
    assertTrue(text.startsWith("Finder found your Jade 1 shaft"), text);
  }
}

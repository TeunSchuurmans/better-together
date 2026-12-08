package io.github.teunschuurmans.bettertogether.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ChatLineTest {
  @Test
  void textTakesTheKindColourAndValuesAreBoldWhite() {
    ChatLine line = ChatLine.success().text("Logged in as ").value("Schuurtj3").build();

    assertEquals(ChatLine.Kind.SUCCESS, line.kind());
    assertEquals(
        List.of(
            new ChatLine.Part("Logged in as ", ChatLine.Kind.SUCCESS.color(), false),
            new ChatLine.Part("Schuurtj3", ChatLine.VALUE, true)),
        line.parts());
  }

  @Test
  void plainJoinsThePartsWithoutColours() {
    ChatLine line = ChatLine.error().text("Not saved: ").value("too many requests").build();

    assertEquals("Not saved: too many requests", line.plain());
  }

  @Test
  void kindsHaveDifferentColours() {
    assertTrue(ChatLine.Kind.INFO.color() != ChatLine.Kind.ERROR.color());
    assertTrue(ChatLine.Kind.SUCCESS.color() != ChatLine.Kind.ERROR.color());
    assertFalse(ChatLine.Kind.ERROR.color() == ChatLine.VALUE);
  }

  @Test
  void buttonCarriesItsCommandAndHover() {
    ChatLine line = ChatLine.info().button("Invite", "/p invite Alice", "Click to invite.").build();

    ChatLine.Part button = line.parts().getFirst();
    assertEquals("[Invite]", button.text());
    assertEquals("/p invite Alice", button.command());
    assertEquals("Click to invite.", button.hover());
    assertEquals(ChatLine.BUTTON, button.color());
  }
}

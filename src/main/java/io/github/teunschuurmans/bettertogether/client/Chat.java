package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.text.ChatLine;
import io.github.teunschuurmans.bettertogether.core.text.Gradient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Turns {@link ChatLine}s into chat text with the Better Together prefix: {@code [<icon>
 * BetterTogether]}, the icon a crossed-pickaxes glyph from the mod's own font and the name in a
 * teal-to-aqua gradient. Messages are local: they go to the player's own chat and are never sent
 * anywhere.
 */
final class Chat {
  static final String NAME = "BetterTogether";
  private static final String ICON = "";
  private static final int BRACKETS = 0x555555;
  private static final int GRADIENT_FROM = 0x1DE9B6;
  private static final int GRADIENT_TO = 0x40C4FF;
  private static final Style ICON_FONT =
      Style.EMPTY.withFont(
          new FontDescription.Resource(
              Identifier.fromNamespaceAndPath(BetterTogetherClient.MOD_ID, "icons")));

  private Chat() {}

  /** {@code [<icon> BetterTogether] }, ready to put in front of a message. */
  static MutableComponent prefix() {
    MutableComponent prefix = Component.empty();
    prefix.append(Component.literal("[").withColor(BRACKETS));
    prefix.append(Component.literal(ICON).withStyle(ICON_FONT.withColor(0xFFFFFF)));
    prefix.append(Component.literal(" "));
    int[] colors = Gradient.colors(NAME, GRADIENT_FROM, GRADIENT_TO);
    for (int i = 0; i < NAME.length(); i++) {
      prefix.append(Component.literal(String.valueOf(NAME.charAt(i))).withColor(colors[i]));
    }
    prefix.append(Component.literal("] ").withColor(BRACKETS));
    return prefix;
  }

  /** The line with the prefix in front. */
  static Component component(ChatLine line) {
    MutableComponent text = prefix();
    for (ChatLine.Part part : line.parts()) {
      text.append(Component.literal(part.text()).withStyle(style -> styleOf(style, part)));
    }
    return text;
  }

  // A button runs its command only when the player clicks it (the game handles the click).
  private static Style styleOf(Style style, ChatLine.Part part) {
    Style result = style.withColor(part.color()).withBold(part.bold());
    if (part.command() != null) {
      result =
          result
              .withClickEvent(new ClickEvent.RunCommand(part.command()))
              .withHoverEvent(new HoverEvent.ShowText(Component.literal(part.hover())));
    }
    return result;
  }

  /** Shows the line in the player's own chat; safe to call from any thread. */
  static void show(Minecraft client, ChatLine line) {
    client.execute(() -> client.gui.hud.getChat().addClientSystemMessage(component(line)));
  }
}

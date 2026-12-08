package io.github.teunschuurmans.bettertogether.core.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A Better Together chat message, kept free of Minecraft classes: plain text in the colour of its
 * kind, with key values (names, numbers) in bold white. The client adds the {@code
 * [BetterTogether]} prefix when it shows the line in the player's own chat.
 */
public record ChatLine(Kind kind, List<Part> parts) {
  /** Bold white, for player names, numbers and other values the player looks for. */
  public static final int VALUE = 0xFFFFFF;

  /** What the message is about; decides the colour of its plain text. */
  public enum Kind {
    /** Neutral information, such as command output. */
    INFO(0xFFFF55),
    /** Something worked, such as a login. */
    SUCCESS(0x55FF55),
    /** Something failed and the player may need to act. */
    ERROR(0xFF5555);

    private final int color;

    Kind(int color) {
      this.color = color;
    }

    /** RGB colour of the plain text. */
    public int color() {
      return color;
    }
  }

  /** Green, for a button the player can click. */
  public static final int BUTTON = 0x55FF55;

  /**
   * A run of text in one colour. When {@code command} is set the text is a button: the game runs
   * that command only when the player clicks it, and {@code hover} explains what it does.
   */
  public record Part(String text, int color, boolean bold, String command, String hover) {
    public Part {
      Objects.requireNonNull(text, "text");
    }

    public Part(String text, int color, boolean bold) {
      this(text, color, bold, null, null);
    }
  }

  public ChatLine {
    Objects.requireNonNull(kind, "kind");
    parts = List.copyOf(parts);
  }

  /** Starts an informational line. */
  public static Builder info() {
    return new Builder(Kind.INFO);
  }

  /** Starts a success line. */
  public static Builder success() {
    return new Builder(Kind.SUCCESS);
  }

  /** Starts an error line. */
  public static Builder error() {
    return new Builder(Kind.ERROR);
  }

  /** The line as a player reads it, without the prefix and colours. */
  public String plain() {
    StringBuilder text = new StringBuilder();
    for (Part part : parts) {
      text.append(part.text());
    }
    return text.toString();
  }

  /** Builds a line part by part. */
  public static final class Builder {
    private final Kind kind;
    private final List<Part> parts = new ArrayList<>();

    private Builder(Kind kind) {
      this.kind = kind;
    }

    /** Adds plain text in the colour of the line's kind. */
    public Builder text(String text) {
      parts.add(new Part(text, kind.color(), false));
      return this;
    }

    /** Adds a value (a name, a number) in bold white. */
    public Builder value(String value) {
      parts.add(new Part(value, VALUE, true));
      return this;
    }

    /**
     * Adds a {@code [label]} button that runs {@code command} when the player clicks it. The mod
     * never runs it on its own.
     */
    public Builder button(String label, String command, String hover) {
      parts.add(
          new Part(
              "[" + label + "]",
              BUTTON,
              true,
              Objects.requireNonNull(command, "command"),
              Objects.requireNonNull(hover, "hover")));
      return this;
    }

    /** The finished line. */
    public ChatLine build() {
      return new ChatLine(kind, parts);
    }
  }
}

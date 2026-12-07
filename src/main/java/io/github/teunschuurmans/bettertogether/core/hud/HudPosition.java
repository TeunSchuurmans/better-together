package io.github.teunschuurmans.bettertogether.core.hud;

import java.util.Locale;
import java.util.Objects;

/**
 * Where a HUD element sits (US-26): a screen corner, the distance in GUI pixels from that corner to
 * the element's nearest edges, and a scale. Anchoring to the nearest corner keeps the element in
 * place when the window is resized or the GUI scale changes.
 */
public record HudPosition(Corner corner, int offsetX, int offsetY, float scale) {
  /** Smallest and largest scale, and how much one scroll step changes it. */
  public static final float MIN_SCALE = 0.5f;

  public static final float MAX_SCALE = 3.0f;
  public static final float SCALE_STEP = 0.1f;

  /** The layout "Reset" goes back to: top left, below most other mods' top-left text. */
  public static final HudPosition DEFAULT = new HudPosition(Corner.TOP_LEFT, 4, 60, 1.0f);

  /** A screen corner. */
  public enum Corner {
    TOP_LEFT(false, false),
    TOP_RIGHT(true, false),
    BOTTOM_LEFT(false, true),
    BOTTOM_RIGHT(true, true);

    private final boolean right;
    private final boolean bottom;

    Corner(boolean right, boolean bottom) {
      this.right = right;
      this.bottom = bottom;
    }

    static Corner of(boolean right, boolean bottom) {
      return right ? (bottom ? BOTTOM_RIGHT : TOP_RIGHT) : (bottom ? BOTTOM_LEFT : TOP_LEFT);
    }

    /** The corner for a stored name; the top left for an unknown or missing one. */
    public static Corner parse(String name) {
      if (name != null) {
        try {
          return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
          // Fall through to the default.
        }
      }
      return TOP_LEFT;
    }
  }

  public HudPosition {
    Objects.requireNonNull(corner, "corner");
    offsetX = Math.max(0, offsetX);
    offsetY = Math.max(0, offsetY);
    scale = clampScale(scale);
  }

  /** The top-left pixel of an element of {@code width} by {@code height} (already scaled). */
  public Point place(int screenWidth, int screenHeight, int width, int height) {
    int x = corner.right ? screenWidth - offsetX - width : offsetX;
    int y = corner.bottom ? screenHeight - offsetY - height : offsetY;
    return clamp(x, y, screenWidth, screenHeight, width, height);
  }

  /**
   * The position of an element dropped with its top-left pixel at {@code x}, {@code y}: anchored to
   * the corner nearest to its centre and kept fully on screen.
   */
  public static HudPosition dropped(
      int x, int y, int width, int height, int screenWidth, int screenHeight, float scale) {
    Point p = clamp(x, y, screenWidth, screenHeight, width, height);
    boolean right = p.x() + width / 2 > screenWidth / 2;
    boolean bottom = p.y() + height / 2 > screenHeight / 2;
    int offsetX = right ? screenWidth - p.x() - width : p.x();
    int offsetY = bottom ? screenHeight - p.y() - height : p.y();
    return new HudPosition(Corner.of(right, bottom), offsetX, offsetY, scale);
  }

  /** This position with the scale changed by {@code steps} scroll steps (negative = smaller). */
  public HudPosition scaled(double steps) {
    float next = Math.round((scale + (float) steps * SCALE_STEP) * 10) / 10f;
    return new HudPosition(corner, offsetX, offsetY, next);
  }

  private static float clampScale(float scale) {
    if (Float.isNaN(scale)) {
      return 1.0f;
    }
    return Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
  }

  private static Point clamp(
      int x, int y, int screenWidth, int screenHeight, int width, int height) {
    int clampedX = Math.max(0, Math.min(x, screenWidth - width));
    int clampedY = Math.max(0, Math.min(y, screenHeight - height));
    return new Point(clampedX, clampedY);
  }

  /** A pixel on the screen. */
  public record Point(int x, int y) {}
}

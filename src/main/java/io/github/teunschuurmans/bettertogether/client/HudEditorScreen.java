package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.core.api.QueueHud;
import io.github.teunschuurmans.bettertogether.core.hud.HudPosition;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;

/**
 * The HUD editor (US-26), opened with {@code /bt gui} or from the settings: drag the queue HUD with
 * the mouse to move it, scroll on it to make it bigger or smaller, Reset puts it back. The position
 * is anchored to the nearest screen corner and saved when the editor closes.
 */
final class HudEditorScreen extends Screen {
  private static final int OUTLINE = 0xFFFFFFFF;
  private static final int OUTLINE_IDLE = 0x80FFFFFF;
  private static final int HINT = 0xFFA0A0A0;
  private static final int BUTTON_WIDTH = 100;
  private static final int BUTTON_HEIGHT = 20;

  private final Screen parent;
  private final ModConfig config;
  private final List<QueueHud.Waiting> blocks;
  private HudPosition position;

  private boolean dragging;
  private double grabX;
  private double grabY;

  HudEditorScreen(Screen parent, ModConfig config, List<QueueHud.Waiting> waiting) {
    super(Component.literal("Better Together HUD editor"));
    this.parent = parent;
    this.config = config;
    this.blocks = waiting.isEmpty() ? QueueHud.sample() : waiting;
    this.position = config.hudPosition();
  }

  /** The position as it is now, before it is saved. */
  HudPosition position() {
    return position;
  }

  @Override
  protected void init() {
    int y = height - BUTTON_HEIGHT - 8;
    addRenderableWidget(
        Button.builder(Component.literal("Reset"), b -> position = HudPosition.DEFAULT)
            .bounds(width / 2 - BUTTON_WIDTH - 2, y, BUTTON_WIDTH, BUTTON_HEIGHT)
            .build());
    addRenderableWidget(
        Button.builder(Component.literal("Done"), b -> onClose())
            .bounds(width / 2 + 2, y, BUTTON_WIDTH, BUTTON_HEIGHT)
            .build());
  }

  private HudPosition.Point topLeft() {
    return QueueHudElement.place(font, blocks, position, width, height);
  }

  private int scaledWidth() {
    return Math.round(QueueHudElement.width(font, blocks) * position.scale());
  }

  private int scaledHeight() {
    return Math.round(QueueHudElement.height(blocks) * position.scale());
  }

  private boolean overHud(double mouseX, double mouseY) {
    HudPosition.Point at = topLeft();
    return mouseX >= at.x()
        && mouseX < at.x() + scaledWidth()
        && mouseY >= at.y()
        && mouseY < at.y() + scaledHeight();
  }

  @Override
  public void extractRenderState(
      GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    super.extractRenderState(graphics, mouseX, mouseY, delta);
    String hint = "Drag the queue HUD to move it, scroll on it to resize it";
    graphics.text(font, hint, (width - font.width(hint)) / 2, height / 2 - 14, CommonColors.WHITE);
    String scale = "Scale: " + Math.round(position.scale() * 100) + "%";
    graphics.text(font, scale, (width - font.width(scale)) / 2, height / 2, HINT);

    HudPosition.Point at = topLeft();
    QueueHudElement.draw(graphics, font, blocks, at.x(), at.y(), position.scale());
    int color = dragging || overHud(mouseX, mouseY) ? OUTLINE : OUTLINE_IDLE;
    outline(graphics, at.x() - 1, at.y() - 1, scaledWidth() + 2, scaledHeight() + 2, color);
  }

  private static void outline(
      GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
    graphics.fill(x, y, x + width, y + 1, color);
    graphics.fill(x, y + height - 1, x + width, y + height, color);
    graphics.fill(x, y, x + 1, y + height, color);
    graphics.fill(x + width - 1, y, x + width, y + height, color);
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && overHud(event.x(), event.y())) {
      HudPosition.Point at = topLeft();
      dragging = true;
      grabX = event.x() - at.x();
      grabY = event.y() - at.y();
      return true;
    }
    return super.mouseClicked(event, doubleClick);
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    if (dragging) {
      moveTo(event.x(), event.y());
      return true;
    }
    return super.mouseDragged(event, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    if (dragging && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
      moveTo(event.x(), event.y());
      dragging = false;
      return true;
    }
    return super.mouseReleased(event);
  }

  private void moveTo(double mouseX, double mouseY) {
    position =
        HudPosition.dropped(
            (int) Math.round(mouseX - grabX),
            (int) Math.round(mouseY - grabY),
            scaledWidth(),
            scaledHeight(),
            width,
            height,
            position.scale());
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    if (scrollY != 0 && overHud(mouseX, mouseY)) {
      // Keep the corner the HUD is anchored to in place while it grows or shrinks.
      position = position.scaled(Math.signum(scrollY));
      return true;
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
  }

  @Override
  public void onClose() {
    config.setHudPosition(position);
    config.save();
    minecraft.gui.setScreen(parent);
  }
}

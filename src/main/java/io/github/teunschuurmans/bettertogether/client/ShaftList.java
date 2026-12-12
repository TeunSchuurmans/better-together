package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.api.ShaftColors;
import io.github.teunschuurmans.bettertogether.core.api.ShaftIcon;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The scrolling list of shafts: a header per section (crystal, gemstone, ore, misc), then one row
 * per shaft with an on/off button and, for gemstone shafts, a Lapis corpse minimum slider.
 */
final class ShaftList extends ContainerObjectSelectionList<ShaftList.Row> {
  private static final int ROW_HEIGHT = 24;
  private static final int ROW_WIDTH = 380;
  private static final int TOGGLE_WIDTH = 64;
  private static final int SLIDER_WIDTH = 64;
  private static final int ICON = 16;
  private static final int GOLD = 0xFFFFAA00;

  private final Minecraft client;

  ShaftList(
      Minecraft minecraft,
      int width,
      int height,
      int y,
      RegistrationForm form,
      List<ShaftChoice> choices) {
    super(minecraft, width, height, y, ROW_HEIGHT);
    this.client = minecraft;
    ShaftChoice.Section section = null;
    for (ShaftChoice choice : choices) {
      if (choice.section() != section) {
        section = choice.section();
        addEntry(new HeaderRow(section.title()));
      }
      addEntry(new ShaftRow(form, choice));
    }
  }

  @Override
  public int getRowWidth() {
    return ROW_WIDTH;
  }

  private void refreshAll() {
    for (Row row : children()) {
      if (row instanceof ShaftRow shaftRow) {
        shaftRow.refresh();
      }
    }
  }

  /** A row of the list. */
  abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {}

  /** A section title such as "Crystal shafts". */
  final class HeaderRow extends Row {
    private final String title;

    HeaderRow(String title) {
      this.title = title;
    }

    @Override
    public void extractContent(
        GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
      int textWidth = client.font.width(title);
      graphics.text(
          client.font,
          title,
          getX() + (getWidth() - textWidth) / 2,
          getY() + (getHeight() - client.font.lineHeight) / 2 + 1,
          GOLD);
    }

    @Override
    public List<? extends GuiEventListener> children() {
      return List.of();
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
      return List.of();
    }
  }

  /** One shaft: its name, an on/off button, and a Lapis minimum slider while it is on. */
  final class ShaftRow extends Row {
    private final RegistrationForm form;
    private final ShaftChoice choice;
    private final Button toggle;
    private final LapisSlider slider;
    private final Checkbox usePoints;
    private final ItemStack icon;
    private final ItemStack lapisIcon;

    ShaftRow(RegistrationForm form, ShaftChoice choice) {
      this.form = form;
      this.choice = choice;
      this.toggle =
          Button.builder(
                  Component.empty(),
                  b -> {
                    choice.setWaiting(form, !choice.waiting(form));
                    // Turning one on or off can fill or free the last queue for every row.
                    refreshAll();
                  })
              .size(TOGGLE_WIDTH, 20)
              .tooltip(
                  Tooltip.create(
                      Component.literal(
                          "Wait in at most "
                              + RegistrationForm.MAX_QUEUES
                              + " queues; turn one off to pick another. Each crystal, each"
                              + " gemstone or ore and Vanguard count as one.")))
              .build();
      this.slider = choice.takesMinimums() ? new LapisSlider(form, choice.family()) : null;
      this.usePoints =
          Checkbox.builder(Component.literal("Use points"), client.font)
              .selected(choice.usesPoints(form))
              .onValueChange((box, on) -> choice.setUsesPoints(form, on))
              .tooltip(
                  Tooltip.create(
                      Component.literal(
                          "Untick to save your points for another queue. This queue then uses"
                              + " waiting time only.")))
              .build();
      this.icon = IconStacks.create(client, ShaftIcon.of(choice));
      this.lapisIcon =
          slider == null ? null : IconStacks.create(client, ShaftIcon.of(CorpseType.LAPIS));
      refresh();
    }

    private void refresh() {
      boolean waiting = choice.waiting(form);
      // The server refuses a fourth queue: at the limit, the shafts that are off can't be picked
      // until one is turned off again.
      boolean full = !waiting && !form.canWaitInMore();
      toggle.active = !full;
      toggle.setMessage(
          full
              ? Component.literal("Max " + RegistrationForm.MAX_QUEUES)
              : waiting
                  ? Component.literal("Waiting").withStyle(ChatFormatting.GREEN)
                  : Component.literal("Off").withStyle(ChatFormatting.GRAY));
      if (slider != null) {
        slider.visible = waiting;
        slider.sync();
      }
      usePoints.visible = waiting;
    }

    @Override
    public void extractContent(
        GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
      int y = getY() + (getHeight() - 20) / 2;
      int iconY = getY() + (getHeight() - ICON) / 2;
      if (icon != null) {
        graphics.fakeItem(icon, getX() + 2, iconY);
      }
      graphics.text(
          client.font,
          choice.name(),
          getX() + 22,
          getY() + (getHeight() - client.font.lineHeight) / 2 + 1,
          0xFF000000 | ShaftColors.of(choice));
      int right = getX() + getWidth();
      toggle.setX(right - TOGGLE_WIDTH);
      toggle.setY(y);
      toggle.extractRenderState(graphics, mouseX, mouseY, delta);
      if (slider != null) {
        int x = toggle.getX() - 4 - SLIDER_WIDTH;
        slider.setX(x);
        slider.setY(y);
        slider.extractRenderState(graphics, mouseX, mouseY, delta);
        if (slider.visible && lapisIcon != null) {
          graphics.fakeItem(lapisIcon, x - ICON - 3, iconY);
        }
      }
      // One column for every row, left of where the Lapis icon and slider sit.
      usePoints.setX(toggle.getX() - 4 - SLIDER_WIDTH - ICON - 7 - usePoints.getWidth());
      usePoints.setY(getY() + (getHeight() - usePoints.getHeight()) / 2);
      usePoints.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** The "Use points" checkbox, for game tests. */
    Checkbox usePointsBox() {
      return usePoints;
    }

    /** The Lapis minimum slider, for game tests; null when the row takes no minimums. */
    AbstractSliderButton lapisSlider() {
      return slider;
    }

    ShaftChoice choice() {
      return choice;
    }

    @Override
    public List<? extends GuiEventListener> children() {
      return slider == null ? List.of(toggle, usePoints) : List.of(toggle, usePoints, slider);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
      return slider == null ? List.of(toggle, usePoints) : List.of(toggle, usePoints, slider);
    }
  }

  /**
   * A 0 to 4 slider for a gemstone family's Lapis corpse minimum. It snaps to whole steps and
   * writes every change straight into the form; Save and quit sends it.
   */
  private static final class LapisSlider extends AbstractSliderButton {
    private final RegistrationForm form;
    private final String family;

    LapisSlider(RegistrationForm form, String family) {
      super(
          0,
          0,
          SLIDER_WIDTH,
          20,
          Component.empty(),
          RegistrationForm.positionOf(form.minimum(family, CorpseType.LAPIS)));
      this.form = form;
      this.family = family;
      setTooltip(Tooltip.create(Component.literal("Minimum amount of Lapis corpses in the shaft")));
      updateMessage();
    }

    /** Moves the handle to the form's value, for example after the shaft was turned off and on. */
    void sync() {
      value = RegistrationForm.positionOf(form.minimum(family, CorpseType.LAPIS));
      updateMessage();
    }

    @Override
    protected void updateMessage() {
      setMessage(
          Component.literal(RegistrationForm.minimumLabel(form.minimum(family, CorpseType.LAPIS)))
              .withColor(ShaftColors.of(CorpseType.LAPIS)));
    }

    @Override
    protected void applyValue() {
      int minimum = RegistrationForm.minimumAt(value);
      form.setMinimum(family, CorpseType.LAPIS, minimum);
      // Snap the handle to the step, so it always sits where the number says.
      value = RegistrationForm.positionOf(minimum);
    }
  }
}

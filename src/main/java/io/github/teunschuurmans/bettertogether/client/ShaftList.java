package io.github.teunschuurmans.bettertogether.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teunschuurmans.bettertogether.core.api.RegistrationForm;
import io.github.teunschuurmans.bettertogether.core.api.ShaftChoice;
import io.github.teunschuurmans.bettertogether.core.api.ShaftColors;
import io.github.teunschuurmans.bettertogether.core.api.ShaftIcon;
import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The scrolling list of shafts: a header per section (crystal, gemstone, ore, misc), then one row
 * per shaft with an on/off button and, for gemstone and ore shafts, a button per corpse minimum.
 */
final class ShaftList extends ContainerObjectSelectionList<ShaftList.Row> {
  private static final int ROW_HEIGHT = 24;
  private static final int ROW_WIDTH = 340;
  private static final int TOGGLE_WIDTH = 64;
  private static final int CORPSE_WIDTH = 22;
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

  /**
   * Clicks on a corpse button are handled here, before the list and the button see them: left
   * raises the minimum, right lowers it. Vanilla lists and buttons only take left clicks, so a
   * right click never reached the row.
   */
  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (isMouseOver(event.x(), event.y())) {
      for (Row row : children()) {
        if (row instanceof ShaftRow shaftRow && shaftRow.clickCorpse(event)) {
          return true;
        }
      }
    }
    return super.mouseClicked(event, doubleClick);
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

  /** One shaft: its name, an on/off button, and corpse minimum buttons while it is on. */
  final class ShaftRow extends Row {
    private final RegistrationForm form;
    private final ShaftChoice choice;
    private final Button toggle;
    private final List<CorpseType> corpses;
    private final List<Button> corpseButtons = new ArrayList<>();
    private final ItemStack icon;
    private final List<ItemStack> corpseIcons = new ArrayList<>();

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
      this.corpses = choice.takesMinimums() ? RegistrationForm.minimumCorpseTypes() : List.of();
      this.icon = IconStacks.create(client, ShaftIcon.of(choice));
      for (CorpseType corpse : corpses) {
        corpseIcons.add(IconStacks.create(client, ShaftIcon.of(corpse)));
        corpseButtons.add(
            Button.builder(
                    Component.empty(),
                    b -> {
                      form.raiseMinimum(choice.family(), corpse);
                      refresh();
                    })
                .size(CORPSE_WIDTH, 20)
                .tooltip(
                    Tooltip.create(
                        Component.literal(
                            "Minimum "
                                + corpse.displayName()
                                + " corpses. Left-click to raise, right-click to lower. At most "
                                + RegistrationForm.MAX_MINIMUM
                                + " each and "
                                + RegistrationForm.MAX_TOTAL_MINIMUM
                                + " in total.")))
                .build());
      }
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
      for (int i = 0; i < corpses.size(); i++) {
        CorpseType corpse = corpses.get(i);
        Button button = corpseButtons.get(i);
        button.visible = waiting;
        button.setMessage(
            Component.literal(String.valueOf(form.minimum(choice.family(), corpse)))
                .withColor(ShaftColors.of(corpse)));
      }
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
      int x = toggle.getX() - 4;
      for (int i = corpseButtons.size() - 1; i >= 0; i--) {
        Button button = corpseButtons.get(i);
        x -= CORPSE_WIDTH + 2;
        button.setX(x);
        button.setY(y);
        button.extractRenderState(graphics, mouseX, mouseY, delta);
        x -= ICON + 1;
        ItemStack corpseIcon = corpseIcons.get(i);
        if (button.visible && corpseIcon != null) {
          graphics.fakeItem(corpseIcon, x, iconY);
        }
        x -= 3;
      }
    }

    /**
     * Raises (left button) or lowers (right button) the corpse minimum under the cursor. Returns
     * false when the click is not on a visible corpse button of this row.
     */
    boolean clickCorpse(MouseButtonEvent event) {
      int mouseButton = event.button();
      if (mouseButton != InputConstants.MOUSE_BUTTON_LEFT
          && mouseButton != InputConstants.MOUSE_BUTTON_RIGHT) {
        return false;
      }
      if (event.y() < getY() || event.y() >= getY() + getHeight()) {
        return false;
      }
      for (int i = 0; i < corpseButtons.size(); i++) {
        Button button = corpseButtons.get(i);
        if (button.visible && button.isMouseOver(event.x(), event.y())) {
          if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT) {
            form.lowerMinimum(choice.family(), corpses.get(i));
          } else {
            form.raiseMinimum(choice.family(), corpses.get(i));
          }
          button.playDownSound(client.getSoundManager());
          refresh();
          return true;
        }
      }
      return false;
    }

    /** The corpse button for a corpse type, for game tests; null when the row has none. */
    Button corpseButton(CorpseType corpse) {
      int index = corpses.indexOf(corpse);
      return index < 0 ? null : corpseButtons.get(index);
    }

    ShaftChoice choice() {
      return choice;
    }

    @Override
    public List<? extends GuiEventListener> children() {
      List<GuiEventListener> children = new ArrayList<>();
      children.add(toggle);
      children.addAll(corpseButtons);
      return children;
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
      List<NarratableEntry> narratables = new ArrayList<>();
      narratables.add(toggle);
      narratables.addAll(corpseButtons);
      return narratables;
    }
  }
}

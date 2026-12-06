package io.github.teunschuurmans.bettertogether.client;

import io.github.teunschuurmans.bettertogether.core.shaft.DumpReport.Helmet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Finds armour stands the client already knows about and reads the SkyBlock id of their helmet. It
 * only looks at entities the game has loaded; it sends nothing.
 */
final class CorpseScanner {
  private CorpseScanner() {}

  /** Calls {@code visitor} with each loaded armour stand that wears an item with a SkyBlock id. */
  static void forEachHelmet(Minecraft client, BiConsumer<ArmorStand, String> visitor) {
    if (client.level == null) {
      return;
    }
    for (Entity entity : client.level.entitiesForRendering()) {
      if (entity instanceof ArmorStand stand) {
        skyblockId(stand.getItemBySlot(EquipmentSlot.HEAD))
            .ifPresent(id -> visitor.accept(stand, id));
      }
    }
  }

  /** Every loaded armour stand with a head item, for the dump command. */
  static List<Helmet> nearbyHelmets(Minecraft client) {
    List<Helmet> helmets = new ArrayList<>();
    if (client.level == null || client.player == null) {
      return helmets;
    }
    for (Entity entity : client.level.entitiesForRendering()) {
      if (entity instanceof ArmorStand stand) {
        ItemStack head = stand.getItemBySlot(EquipmentSlot.HEAD);
        if (!head.isEmpty()) {
          helmets.add(new Helmet(skyblockId(head), stand.distanceTo(client.player)));
        }
      }
    }
    return helmets;
  }

  /** How many armour stands the client has loaded, for the dump command. */
  static int armourStandCount(Minecraft client) {
    if (client.level == null) {
      return 0;
    }
    int count = 0;
    for (Entity entity : client.level.entitiesForRendering()) {
      if (entity instanceof ArmorStand) {
        count++;
      }
    }
    return count;
  }

  /** The SkyBlock item id Hypixel stores in the item's custom data, if any. */
  private static Optional<String> skyblockId(ItemStack stack) {
    if (stack.isEmpty()) {
      return Optional.empty();
    }
    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
    if (data == null) {
      return Optional.empty();
    }
    String id = data.copyTag().getStringOr("id", "");
    return id.isEmpty() ? Optional.empty() : Optional.of(id);
  }
}

package io.github.teunschuurmans.bettertogether.client;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import io.github.teunschuurmans.bettertogether.BetterTogetherClient;
import io.github.teunschuurmans.bettertogether.core.api.ShaftIcon;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns a {@link ShaftIcon} into an item stack to draw. Uses Hypixel's model only while its server
 * resource pack is loaded, so outside Hypixel the vanilla fallback shows instead of a missing
 * model. Heads get their skin from Mojang's skin server; nothing is bundled.
 */
final class IconStacks {
  private static final Logger LOGGER = LoggerFactory.getLogger(BetterTogetherClient.MOD_ID);

  private IconStacks() {}

  /** The stack to draw, or null when items can't be made yet (before registries load). */
  static ItemStack create(Minecraft minecraft, ShaftIcon icon) {
    try {
      ItemStack stack =
          new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(icon.vanillaItem())));
      String definition = icon.modelDefinition();
      if (definition != null
          && minecraft.getResourceManager().getResource(Identifier.parse(definition)).isPresent()) {
        stack.set(DataComponents.ITEM_MODEL, Identifier.parse(icon.hypixelModel()));
      }
      String textures = icon.texturesProperty();
      if (textures != null) {
        PropertyMap properties =
            new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", textures)));
        UUID id = UUID.nameUUIDFromBytes(icon.skinHash().getBytes(StandardCharsets.UTF_8));
        stack.set(
            DataComponents.PROFILE,
            ResolvableProfile.createResolved(new GameProfile(id, "bt_icon", properties)));
      }
      if (icon.dyeColor() != null) {
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(icon.dyeColor()));
      }
      return stack;
    } catch (RuntimeException e) {
      // Item stacks need the registries; at the title screen they may not exist yet.
      LOGGER.debug("No icon for {}", icon, e);
      return null;
    }
  }
}

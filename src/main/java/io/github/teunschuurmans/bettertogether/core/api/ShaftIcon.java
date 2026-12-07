package io.github.teunschuurmans.bettertogether.core.api;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import io.github.teunschuurmans.bettertogether.core.shaft.ShaftCategory;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Which icon the screen shows for a shaft or corpse. Holds identifiers only, never images: a model
 * from Hypixel's server resource pack (used while that pack is loaded), a vanilla item as fallback,
 * and for heads a skin texture hash that Minecraft loads from Mojang's skin server. The model and
 * texture identifiers come from the NotEnoughUpdates item repository (MIT).
 *
 * @param hypixelModel item model in Hypixel's pack, such as {@code
 *     hypixel_skyblock:item/uncategorized/ruby_crystal}, or null
 * @param vanillaItem vanilla item id, such as {@code minecraft:red_stained_glass}
 * @param skinHash texture hash on textures.minecraft.net for a {@code minecraft:player_head}, or
 *     null
 * @param dyeColor RGB colour for dyeable items such as a leather helmet, or null
 */
public record ShaftIcon(
    String hypixelModel, String vanillaItem, String skinHash, Integer dyeColor) {
  private static final String PACK = "hypixel_skyblock:";

  /** Littlefoot's head as shown in the Bestiary. */
  private static final String LITTLEFOOT_SKIN =
      "6cce41cd32db68f699c281f83f20766c83c97fd49664eb8c7584b9f343d960d1";

  /** The Mineral Helmet that Tungsten corpses wear. */
  private static final String MINERAL_HELMET_SKIN =
      "a95280a7b21b06e3887f165c8ca7a03bfac96378acd96cdf5944bcd08a0b6587";

  /** The colour of the Yog Helmet that Umber corpses wear. */
  private static final int YOG_HELMET_COLOR = 13120000;

  /** Stained glass colour per gemstone, for the vanilla fallback. */
  private static final Map<String, String> GEM_COLORS =
      Map.ofEntries(
          Map.entry("Topaz", "yellow"),
          Map.entry("Sapphire", "light_blue"),
          Map.entry("Amethyst", "purple"),
          Map.entry("Amber", "orange"),
          Map.entry("Jade", "lime"),
          Map.entry("Ruby", "red"),
          Map.entry("Onyx", "black"),
          Map.entry("Aquamarine", "blue"),
          Map.entry("Citrine", "brown"),
          Map.entry("Peridot", "green"),
          Map.entry("Jasper", "magenta"),
          Map.entry("Opal", "white"));

  /** Crystals Hypixel added with the Glacite Tunnels keep their models in another folder. */
  private static final Set<String> GLACITE_CRYSTALS =
      Set.of("Onyx", "Aquamarine", "Citrine", "Peridot", "Opal");

  /** A plain vanilla item. */
  public static ShaftIcon vanilla(String item) {
    return new ShaftIcon(null, item, null, null);
  }

  /** The icon for a row of the shaft list. */
  public static ShaftIcon of(ShaftChoice choice) {
    String name = choice.isGemOre() ? choice.family() : choice.type().family();
    String id = name.toLowerCase(Locale.ROOT);
    if (!choice.isGemOre() && choice.type().category() == ShaftCategory.CRYSTAL) {
      String folder = GLACITE_CRYSTALS.contains(name) ? "glacite/crystal" : "uncategorized";
      return new ShaftIcon(
          PACK + "item/" + folder + "/" + id + "_crystal",
          "minecraft:" + GEM_COLORS.get(name) + "_stained_glass",
          null,
          null);
    }
    return switch (name) {
      // Until the Vanguard corpse's helmet is known, a vanilla stand-in.
      case "Vanguard" -> vanilla("minecraft:packed_ice");
      case "Littlefoot's Den" ->
          new ShaftIcon(null, "minecraft:player_head", LITTLEFOOT_SKIN, null);
      case "Titanium" ->
          new ShaftIcon(
              PACK + "item/uncategorized/titanium", "minecraft:polished_diorite", null, null);
      case "Umber" ->
          new ShaftIcon(
              PACK + "item/glacite/umber/umber", "minecraft:brown_terracotta", null, null);
      case "Tungsten" ->
          new ShaftIcon(PACK + "item/glacite/tungsten/tungsten", "minecraft:clay", null, null);
      default -> {
        String folder =
            name.equals("Opal") ? "slayer/blaze/gemstones" : "collections/gemstone/" + id;
        yield new ShaftIcon(
            PACK + "item/" + folder + "/perfect_" + id + "_gem",
            "minecraft:" + GEM_COLORS.get(name) + "_stained_glass_pane",
            null,
            null);
      }
    };
  }

  /** The helmet a frozen corpse of this type wears. */
  public static ShaftIcon of(CorpseType corpse) {
    return switch (corpse) {
      case LAPIS -> vanilla("minecraft:sea_lantern");
      case UMBER -> new ShaftIcon(null, "minecraft:leather_helmet", null, YOG_HELMET_COLOR);
      case TUNGSTEN -> new ShaftIcon(null, "minecraft:player_head", MINERAL_HELMET_SKIN, null);
      case VANGUARD -> vanilla("minecraft:packed_ice");
    };
  }

  /**
   * Where the model's definition lives in a resource pack, to check that Hypixel's pack is loaded:
   * {@code hypixel_skyblock:item/x} is defined in {@code
   * assets/hypixel_skyblock/items/item/x.json}, so this returns {@code item/x.json} under the
   * {@code items/} folder, as a namespaced path.
   */
  public String modelDefinition() {
    if (hypixelModel == null) {
      return null;
    }
    int colon = hypixelModel.indexOf(':');
    return hypixelModel.substring(0, colon + 1)
        + "items/"
        + hypixelModel.substring(colon + 1)
        + ".json";
  }

  /** The {@code textures} property value Minecraft expects on a player head, or null. */
  public String texturesProperty() {
    if (skinHash == null) {
      return null;
    }
    String json =
        "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/"
            + skinHash
            + "\"}}}";
    return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }
}

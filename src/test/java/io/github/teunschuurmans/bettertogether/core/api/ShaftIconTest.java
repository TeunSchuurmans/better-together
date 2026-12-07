package io.github.teunschuurmans.bettertogether.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.teunschuurmans.bettertogether.core.shaft.CorpseType;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Every row and corpse has an icon with a vanilla fallback. */
class ShaftIconTest {
  private static ShaftIcon icon(String name) {
    return ShaftIcon.of(
        ShaftChoice.all().stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow());
  }

  @Test
  void everyRowAndCorpseHasAVanillaFallback() {
    for (ShaftChoice choice : ShaftChoice.all()) {
      ShaftIcon icon = ShaftIcon.of(choice);
      assertNotNull(icon.vanillaItem(), choice.name());
      assertTrue(icon.vanillaItem().matches("minecraft:[a-z_]+"), icon.vanillaItem());
    }
    for (CorpseType corpse : CorpseType.values()) {
      assertNotNull(ShaftIcon.of(corpse).vanillaItem(), corpse.name());
    }
  }

  @Test
  void gemsUsePerfectGemstonesAndCrystalsUseCrystals() {
    assertEquals(
        "hypixel_skyblock:item/collections/gemstone/ruby/perfect_ruby_gem",
        icon("Ruby").hypixelModel());
    assertEquals("minecraft:red_stained_glass_pane", icon("Ruby").vanillaItem());
    assertEquals(
        "hypixel_skyblock:item/uncategorized/ruby_crystal", icon("Ruby Crystal").hypixelModel());
    assertEquals(
        "hypixel_skyblock:item/glacite/crystal/opal_crystal", icon("Opal Crystal").hypixelModel());
    assertEquals(
        "hypixel_skyblock:item/slayer/blaze/gemstones/perfect_opal_gem",
        icon("Opal").hypixelModel());
    assertEquals("hypixel_skyblock:item/glacite/umber/umber", icon("Umber").hypixelModel());
  }

  @Test
  void findsTheModelDefinitionInThePack() {
    assertEquals(
        "hypixel_skyblock:items/item/uncategorized/titanium.json",
        icon("Titanium").modelDefinition());
    assertNull(icon("Vanguard").modelDefinition());
  }

  @Test
  void headsCarryTheirSkinUrl() {
    ShaftIcon littlefoot = icon("Littlefoot's Den");
    assertEquals("minecraft:player_head", littlefoot.vanillaItem());
    String json =
        new String(
            Base64.getDecoder().decode(littlefoot.texturesProperty()), StandardCharsets.UTF_8);
    assertTrue(json.contains("http://textures.minecraft.net/texture/" + littlefoot.skinHash()));
    assertNull(ShaftIcon.of(CorpseType.LAPIS).texturesProperty());
    assertEquals(13120000, ShaftIcon.of(CorpseType.UMBER).dyeColor());
  }
}

package io.github.teunschuurmans.bettertogether.core.shaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class ShaftTypeTest {

  @ParameterizedTest(name = "[{index}] {0} -> {1}")
  @CsvSource({
    "TOPA1, TOPAZ_1",
    "TOPA_1, TOPAZ_1",
    "sapp2, SAPPHIRE_2",
    "FAIR1, VANGUARD",
    "JASP_C, JASPER_CRYSTAL",
    "' OPALC ', OPAL_CRYSTAL",
    "LITT_L, LITTLEFOOTS_DEN",
  })
  void findsTypeByCode(String code, ShaftType expected) {
    assertEquals(Optional.of(expected), ShaftType.fromCode(code));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "TOPA", "TOPA3", "XXXX1", "m97AB"})
  void returnsEmptyForUnknownCode(String code) {
    assertTrue(ShaftType.fromCode(code).isEmpty());
  }

  @ParameterizedTest
  @EnumSource(ShaftType.class)
  void roundTripsOwnCode(ShaftType type) {
    assertEquals(Optional.of(type), ShaftType.fromCode(type.code()));
  }

  @Test
  void codesAreUnique() {
    Set<String> codes = new HashSet<>();
    for (ShaftType type : ShaftType.values()) {
      assertTrue(codes.add(type.code()), "duplicate code " + type.code());
    }
  }

  @Test
  void crystalSharesFamilyWithNormalVariant() {
    assertEquals(ShaftType.JASPER.family(), ShaftType.JASPER_CRYSTAL.family());
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> ShaftType.fromCode(null));
  }
}

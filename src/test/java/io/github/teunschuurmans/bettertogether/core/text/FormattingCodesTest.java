package io.github.teunschuurmans.bettertogether.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FormattingCodesTest {

  @ParameterizedTest(name = "[{index}] \"{0}\" -> \"{1}\"")
  @CsvSource(
      delimiter = '|',
      value = {
        "Glacite Mineshaft | Glacite Mineshaft",
        "§bGlacite Mineshaft | Glacite Mineshaft",
        "§6§lTOPAZ §r§7Shaft | TOPAZ Shaft",
        "§AUpper §Lcase | Upper case",
        "§x§f§f§0§0§0§0Hex | Hex",
      })
  void stripsFormattingCodes(String input, String expected) {
    assertEquals(expected, FormattingCodes.strip(input));
  }

  @Test
  void keepsSectionSignWithoutValidCode() {
    assertEquals("50§ off §z", FormattingCodes.strip("50§ off §z"));
  }

  @Test
  void keepsTrailingSectionSign() {
    assertEquals("end§", FormattingCodes.strip("end§"));
  }

  @ParameterizedTest(name = "[{index}] \"{0}\" -> \"{1}\"")
  @CsvSource(
      delimiter = '|',
      value = {
        "12/15/26 m10§u2DE AQUA_2 | 12/15/26 m102DE AQUA_2",
        "§6§lTOPAZ §r§7Shaft | TOPAZ Shaft",
        "www.hypixel.ne§gt | www.hypixel.net",
        "a§ b§z | ab",
        "end§ | end",
      })
  void stripAllRemovesEveryCodeLikeTheGameDoes(String input, String expected) {
    assertEquals(expected, FormattingCodes.stripAll(input));
  }

  @Test
  void stripAllRejectsNull() {
    assertThrows(NullPointerException.class, () -> FormattingCodes.stripAll(null));
  }

  @Test
  void returnsEmptyForEmpty() {
    assertEquals("", FormattingCodes.strip(""));
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> FormattingCodes.strip(null));
  }
}

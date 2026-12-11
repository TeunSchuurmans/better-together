package io.github.teunschuurmans.bettertogether.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class AboutTextTest {
  private static final String REPO = "https://github.com/TeunSchuurmans/better-together";

  @Test
  void showsNameVersionAndCredits() {
    AboutText about =
        new AboutText(
            "Better Together",
            "0.5.1",
            "Find partners.",
            List.of("TeunSchuurmans"),
            "MIT",
            REPO,
            REPO + "/issues");

    assertEquals("Better Together v0.5.1", about.heading());
    assertEquals("Made by TeunSchuurmans · MIT License", about.credits());
    assertEquals(REPO, about.sourceUrl());
    assertEquals(REPO + "/issues", about.issuesUrl());
  }

  @Test
  void missingValuesGetDefaultsAndBlankLinksAreDropped() {
    AboutText about = new AboutText(null, " ", null, null, null, "", null);

    assertEquals("Better Together vdev", about.heading());
    assertEquals("", about.description());
    assertEquals("", about.credits());
    assertNull(about.sourceUrl());
    assertNull(about.issuesUrl());
  }

  @Test
  void joinsSeveralAuthorsAndSkipsBlankOnes() {
    AboutText about = new AboutText("X", "1", "", List.of("Alice", " ", "Bob"), "", null, null);

    assertEquals("Made by Alice, Bob", about.credits());
  }

  @Test
  void wrapsBetweenWords() {
    // One width unit per character keeps the test independent of the game font.
    List<String> lines = AboutText.wrap("one two three four", 9, String::length);

    assertEquals(List.of("one two", "three", "four"), lines);
  }

  @Test
  void longWordGetsItsOwnLine() {
    assertEquals(
        List.of("a", "abcdefghij", "b"), AboutText.wrap("a abcdefghij b", 5, String::length));
  }

  @Test
  void emptyTextHasNoLines() {
    assertEquals(List.of(), AboutText.wrap("   ", 10, String::length));
  }
}

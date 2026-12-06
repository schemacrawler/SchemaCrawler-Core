/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.inflection;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class SingularizerWordListsTest {

  private static Map<String, String> parsePairs(final String text) throws IOException {
    return SingularizerWordLists.parsePairs(new BufferedReader(new StringReader(text)), "test");
  }

  private static Set<String> parseWords(final String text) throws IOException {
    return SingularizerWordLists.parseWords(new BufferedReader(new StringReader(text)), "test");
  }

  @Test
  @DisplayName("The word lists in the resources load, and hold the words that the rules need")
  public void loadsResources() {
    final SingularizerWordLists words = SingularizerWordLists.load();

    assertThat(words.irregular().get("people"), is("person"));
    assertThat(words.irregular().get("criteria"), is("criterion"));
    assertThat(words.irregular().get("menus"), is("menu"));
    assertThat(words.invariant().contains("data"), is(true));
    assertThat(words.invariant().contains("media"), is(true));
    assertThat(words.singularS().contains("status"), is(true));
    assertThat(words.f().contains("wolf"), is(true));
    assertThat(words.ie().contains("movie"), is(true));
    assertThat(words.o().contains("hero"), is(true));
    assertThat(words.che().contains("cache"), is(true));
    assertThat(words.men().contains("specimen"), is(true));
    assertThat(words.prepositions().contains("in"), is(true));
    assertThat(words.prepositions().contains("of"), is(true));
  }

  @Test
  @DisplayName("Comments, blank lines and case are handled when reading words")
  public void parsesWords() throws IOException {
    final Set<String> words = parseWords("# A comment\n\nSeries\n  news  \n# Another\nfish\n");

    assertThat(words, is(Set.of("series", "news", "fish")));
  }

  @Test
  @DisplayName("Comments, blank lines and case are handled when reading pairs")
  public void parsesPairs() throws IOException {
    final Map<String, String> pairs = parsePairs("# A comment\n\nPeople=Person\n men=man \n");

    assertThat(pairs, is(Map.of("people", "person", "men", "man")));
  }

  @Test
  @DisplayName("A line with more than one word is an error that names the source and the line")
  public void severalWordsOnALine() {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> parseWords("series\nnews fish\n"));

    assertThat(e.getMessage(), containsString("<test>"));
    assertThat(e.getMessage(), containsString("line 2"));
    assertThat(e.getMessage(), containsString("not a single word"));
  }

  @Test
  @DisplayName("A pair in a list of words is an error")
  public void pairInWordList() {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> parseWords("men=man\n"));

    assertThat(e.getMessage(), containsString("not a single word"));
  }

  @Test
  @DisplayName("A line that is not a pair with a word on both sides is an error")
  public void badPair() {
    for (final String pair : new String[] {"people=", "=person", "people", "a=b c", "a b=c"}) {
      final IllegalArgumentException e =
          assertThrows(IllegalArgumentException.class, () -> parsePairs(pair + "\n"));
      assertThat(e.getMessage(), containsString("<test>"));
      assertThat(e.getMessage(), containsString("not a plural=singular pair"));
    }
  }

  @Test
  @DisplayName("The classical plural of a word is built by replacing its ending")
  public void classicalPlurals() {
    assertThat(
        SingularizerWordLists.classicalPlurals(Set.of("criterion", "ganglion"), "on", "a", "test"),
        is(Map.of("criteria", "criterion", "ganglia", "ganglion")));
    assertThat(
        SingularizerWordLists.classicalPlurals(Set.of("cherub"), "", "im", "test"),
        is(Map.of("cherubim", "cherub")));
    assertThat(
        SingularizerWordLists.classicalPlurals(Set.of("status"), "us", "us", "test"), is(Map.of()));
  }

  @Test
  @DisplayName("A classical word that does not have the ending of its list is an error")
  public void classicalWordWithWrongEnding() {
    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class,
            () -> SingularizerWordLists.classicalPlurals(Set.of("alga"), "on", "a", "on-a"));

    assertThat(e.getMessage(), containsString("<on-a>"));
    assertThat(e.getMessage(), containsString("<alga>"));
  }

  @Test
  @DisplayName("The classical lists are loaded with the irregular plurals")
  public void loadsClassicalLists() {
    final SingularizerWordLists words = SingularizerWordLists.load();

    assertThat(words.irregular().get("foramina"), is("foramen"));
    assertThat(words.irregular().get("phalanges"), is("phalanx"));
    assertThat(words.irregular().get("cherubim"), is("cherub"));
    assertThat(words.singularS().contains("nimbus"), is(true));
    assertThat(words.singularS().contains("iris"), is(true));
  }
}

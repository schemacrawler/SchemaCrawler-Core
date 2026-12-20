/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import us.fatehi.utility.database.IgnoreClassWords.ClassWord;

/** Tests the class words that are read from the resource, and the predicate that uses them. */
public class IgnoreClassWordsTest {

  private static final IgnoreClassWords CLASS_WORDS = new IgnoreClassWords();

  @Test
  public void allFieldsOfEachLineAreRead() {
    final List<ClassWord> classWords = IgnoreClassWords.readClassWords();

    assertThat(classWords, hasSize(26));
    assertThat(classWords, hasItem(new ClassWord("number", "num", "Label", "Invoice_Number")));
    assertThat(
        classWords, hasItem(new ClassWord("datetime", "dttm", "Chronology", "Created_DateTime")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"number", "Number", "NUMBER", "numbers", "status", "type", "value"})
  public void classWords(final String word) {
    assertThat(CLASS_WORDS.test(word), is(true));
  }

  @ParameterizedTest
  @ValueSource(strings = {"dttm", "DESC", "stat", "qty", "Pct"})
  public void abbreviations(final String word) {
    assertThat(CLASS_WORDS.test(word), is(true));
  }

  @Test
  public void everyClassWordAndAbbreviationMatches() {
    for (final ClassWord classWord : IgnoreClassWords.readClassWords()) {
      assertThat(classWord.classWord(), CLASS_WORDS.test(classWord.classWord()), is(true));
      assertThat(classWord.abbreviation(), CLASS_WORDS.test(classWord.abbreviation()), is(true));
    }
  }

  @Test
  public void nullAndBlankWords() {
    assertThat(CLASS_WORDS.test(null), is(false));
    assertThat(CLASS_WORDS.test(""), is(false));
    assertThat(CLASS_WORDS.test("  "), is(false));
  }

  @ParameterizedTest
  @ValueSource(strings = {"customer", "order", "address", "numberless", "typewriter"})
  public void ordinaryWords(final String word) {
    assertThat(CLASS_WORDS.test(word), is(false));
  }
}

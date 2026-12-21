/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class IgnoreSystemWordsTest {

  private static final IgnoreSystemWords SYSTEM_WORDS = new IgnoreSystemWords();

  @ParameterizedTest
  @ValueSource(
      strings = {
        "rowguid",
        "RowGuid",
        "ROWGUID",
        "msrepl",
        "rowid",
        "RowId",
        "ctid",
        "tableoid",
        "null",
        "pkey",
        "fkey",
        "ibfk",
        "idx",
        "seq",
        " rowguid "
      })
  public void systemWords(final String word) {
    assertThat(SYSTEM_WORDS.test(word), is(true));
  }

  @Test
  public void nullAndBlankWords() {
    assertThat(SYSTEM_WORDS.test(null), is(false));
    assertThat(SYSTEM_WORDS.test(""), is(false));
    assertThat(SYSTEM_WORDS.test("  "), is(false));
  }

  @ParameterizedTest
  @ValueSource(strings = {"customer", "version", "pkeyword", "nullable", "rowguids", "row"})
  public void ordinaryWords(final String word) {
    assertThat(SYSTEM_WORDS.test(word), is(false));
  }
}

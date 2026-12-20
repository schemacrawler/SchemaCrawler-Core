/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static us.fatehi.utility.Utility.isBlank;

import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Tells whether a single word is a system word: a word that a database engine adds to the names of
 * its own objects, such as {@code rowguid}, or that databases put in generated names, such as
 * {@code pkey}. Such a word says nothing about the schema, wherever it is found. The check is for a
 * whole word, so a longer word that contains a system word is not a system word.
 */
public final class IgnoreSystemWords implements Predicate<String> {

  private static final Set<String> SYSTEM_WORDS =
      Set.of(
          // Words of columns that the database engine adds or reserves
          "rowguid", // SQL Server
          "msrepl", // SQL Server
          "rowid", // Oracle, SQLite
          "ctid", // PostgreSQL
          "tableoid", // PostgreSQL
          // Words of generated names
          "null",
          "pkey",
          "fkey",
          "ibfk",
          "idx",
          "seq");

  /**
   * Checks whether a word is a system word, without regard to letter case.
   *
   * @param word A single word, which may be null or blank
   * @return True if the word is a system word, and false for any other, null or blank word
   */
  @Override
  public boolean test(final String word) {
    if (isBlank(word)) {
      return false;
    }
    return SYSTEM_WORDS.contains(word.strip().toLowerCase(Locale.ROOT));
  }
}

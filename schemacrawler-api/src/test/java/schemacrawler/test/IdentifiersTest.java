/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.IdentifierQuotingStrategy;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.IdentifiersBuilder;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

public class IdentifiersTest {

  private final Identifiers identifiers = Identifiers.STANDARD;

  @Test
  public void blank() {
    final String[] words = {
      "  ", "\t",
    };
    for (final String word : words) {
      assertThat(word, identifiers.isReservedWord(word), is(false));
      assertThat(word, identifiers.isToBeQuoted(word), is(true));
    }
  }

  @Test
  @CaptureLogs
  public void driverFailureFallsBackToStandardReservedWords(final CapturedLogs logs)
      throws Exception {
    final Connection connection = mock(Connection.class);
    when(connection.getMetaData()).thenThrow(new SQLException("Simulated driver failure"));

    final Identifiers failedIdentifiers =
        IdentifiersBuilder.builder().fromConnection(connection).toOptions();

    // Connection-specific information is skipped, and the SQL 2003 reserved words
    // remain
    assertThat(failedIdentifiers.isReservedWord("SELECT"), is(true));
    assertThat(
        logs.contains(Level.WARNING, "Could not obtain connection-specific information"), is(true));
  }

  @Test
  public void empty() {
    final String[] words = {
      "", null,
    };
    for (final String word : words) {
      assertThat(word, identifiers.isReservedWord(word), is(false));
      assertThat(word, identifiers.isToBeQuoted(word), is(false));
    }
  }

  @Test
  public void fromOptionsKeepsDatabaseReservedWords() throws Exception {
    final DatabaseMetaData metaData = mock(DatabaseMetaData.class);
    when(metaData.getSQLKeywords()).thenReturn("databaseword");
    final Connection connection = mock(Connection.class);
    when(connection.getMetaData()).thenReturn(metaData);
    final Identifiers databaseIdentifiers =
        IdentifiersBuilder.builder().fromConnection(connection).toOptions();

    final Identifiers copiedIdentifiers =
        IdentifiersBuilder.builder().fromOptions(databaseIdentifiers).toOptions();

    assertThat(copiedIdentifiers.isReservedWord("DATABASEWORD"), is(true));
    assertThat(copiedIdentifiers.isReservedWord("SELECT"), is(true));
  }

  @Test
  public void quoteAllStrategy() {
    final Identifiers quoteAll =
        IdentifiersBuilder.builder()
            .withIdentifierQuotingStrategy(IdentifierQuotingStrategy.quote_all)
            .toOptions();
    assertThat(quoteAll.isToBeQuoted("goodname"), is(true));
    assertThat(quoteAll.isToBeQuoted("update"), is(true));
    assertThat(quoteAll.isToBeQuoted("q2W"), is(true));
    assertThat(quoteAll.isToBeQuoted(""), is(false));
    assertThat(quoteAll.isToBeQuoted(null), is(false));
  }

  @Test
  public void quotedIdentifiers() {
    final String[] words = {
      "1234", "w@w", "e.e", "१२३४५६७८९०", "Celebrity Updates", "Trail ", " leaD", "q2W", "W_w"
    };
    for (final String word : words) {
      assertThat(word, identifiers.isReservedWord(word), is(false));
      assertThat(word, identifiers.isToBeQuoted(word), is(true));
    }
  }

  @Test
  public void quotedNames() {
    final String[] names = {"one name", "\"UPDATE\"", "1234", "goodname", "\"goodname\""};
    final String[] quotedNames = {
      "\"one name\"", "\"UPDATE\"", "\"1234\"", "goodname", "\"goodname\""
    };
    for (int i = 0; i < names.length; i++) {
      final String name = names[i];
      final String quotedName = quotedNames[i];
      assertThat(quotedName, equalTo(identifiers.quoteName(name)));
    }
  }

  @Test
  public void quoteIfSpecialCharactersStrategy() {
    final Identifiers quoteSpecial =
        IdentifiersBuilder.builder()
            .withIdentifierQuotingStrategy(IdentifierQuotingStrategy.quote_if_special_characters)
            .toOptions();
    // Reserved words are NOT quoted under this strategy
    assertThat(quoteSpecial.isToBeQuoted("update"), is(false));
    assertThat(quoteSpecial.isToBeQuoted("select"), is(false));
    // Special characters require quoting
    assertThat(quoteSpecial.isToBeQuoted("w@w"), is(true));
    assertThat(quoteSpecial.isToBeQuoted("1234"), is(true));
    // Mixed case requires quoting
    assertThat(quoteSpecial.isToBeQuoted("q2W"), is(true));
    // Plain identifiers do not
    assertThat(quoteSpecial.isToBeQuoted("goodname"), is(false));
    assertThat(quoteSpecial.isToBeQuoted("GOODNAME"), is(false));
  }

  @Test
  public void quoteNoneStrategy() {
    final Identifiers quoteNone =
        IdentifiersBuilder.builder()
            .withIdentifierQuotingStrategy(IdentifierQuotingStrategy.quote_none)
            .toOptions();
    assertThat(quoteNone.isToBeQuoted("goodname"), is(false));
    assertThat(quoteNone.isToBeQuoted("update"), is(false));
    assertThat(quoteNone.isToBeQuoted("w@w"), is(false));
    assertThat(quoteNone.isToBeQuoted("q2W"), is(false));
  }

  @Test
  public void sqlReservedWords() {
    final String[] words = {
      "update", "UPDATE",
    };
    for (final String word : words) {
      assertThat(word, identifiers.isReservedWord(word), is(true));
      assertThat(word, identifiers.isToBeQuoted(word), is(true));
    }
  }

  @Test
  public void unquotedIdentifiers() {
    final String[] words = {
      "qwer", "QWER", "Q2W", "q2w", "w_w", "W_W", "_W", "W_", "हम", "ह७म", "७म", "ह७", "हिंदी",
      "दी८दी"
    };
    for (final String word : words) {
      assertThat(word, identifiers.isReservedWord(word), is(false));
      assertThat(word, identifiers.isToBeQuoted(word), is(false));
    }
  }
}

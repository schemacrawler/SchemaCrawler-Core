/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import schemacrawler.filter.CatalogProjectionBuilder;
import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ResultsColumns;
import schemacrawler.schema.Schema;
import schemacrawler.schemacrawler.GrepOptions;
import schemacrawler.schemacrawler.GrepOptionsBuilder;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.exceptions.DatabaseAccessException;
import schemacrawler.schemacrawler.exceptions.InternalRuntimeException;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.utility.SQLRuntimeException;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;

@WithTestDatabase
public class SchemaCrawlerUtilityTest {

  @Test
  @WithSystemProperty(key = "SC_WITHOUT_DATABASE_PLUGIN", value = "hsqldb")
  @CaptureLogs
  public void getCatalog(final DatabaseConnectionSource connectionSource, final CapturedLogs logs)
      throws Exception {
    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(connectionSource, newSchemaCrawlerOptions());
    assertThat(catalog, is(not(nullValue())));
    final Schema[] schemas = catalog.getSchemas().toArray(new Schema[0]);
    assertThat("Schema count does not match", schemas, arrayWithSize(6));

    assertThat(logs.contains(Level.INFO, "Retrieving catalog"), is(true));
    assertThat(logs.contains(Level.INFO, Pattern.compile("Retrieved \\d+ schemas")), is(true));
    assertThat(logs.contains(Level.INFO, Pattern.compile("Retrieved \\d+ tables")), is(true));
  }

  @Test
  public void getCatalogClosedConnection(final Connection connection) throws Exception {
    final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(connection);
    connection.close();
    assertThrows(
        SQLRuntimeException.class,
        () -> SchemaCrawlerUtility.getCatalog(connectionSource, newSchemaCrawlerOptions()));
  }

  @Test
  public void getCatalogMissingPlugin(final DatabaseConnectionSource connectionSource)
      throws Exception {
    final InternalRuntimeException exception =
        assertThrows(
            InternalRuntimeException.class,
            () -> SchemaCrawlerUtility.getCatalog(connectionSource, newSchemaCrawlerOptions()));
    assertThat(exception.getMessage(), containsString("hsqldb"));
  }

  @Test
  @WithSystemProperty(key = "SC_WITHOUT_DATABASE_PLUGIN", value = "hsqldb")
  public void getCatalogReturnsLimitedBaselineBeforeGrep(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final GrepOptions grepOptions =
        GrepOptionsBuilder.builder()
            .includeGreppedColumns(
                new RegularExpressionInclusionRule(Pattern.compile(".*NEVER_MATCH.*")))
            .toOptions();
    final SchemaCrawlerOptions options =
        newSchemaCrawlerOptions()
            .withLimitOptions(
                LimitOptionsBuilder.builder()
                    .includeTables(Pattern.compile(".*BOOKAUTHORS"))
                    .toOptions())
            .withGrepOptions(grepOptions);

    final Catalog baseline = SchemaCrawlerUtility.getCatalog(connectionSource, options);
    final Schema schema = baseline.lookupSchema("PUBLIC.BOOKS").orElseThrow();
    assertThat(baseline.getTables(schema), hasSize(1));
    assertThat(baseline.lookupTable(schema, "BOOKS").isEmpty(), is(true));

    final Catalog unrestrictedProjection = CatalogProjectionBuilder.builder(baseline).build();
    assertThat(unrestrictedProjection.getTables(schema), hasSize(1));
    assertThat(unrestrictedProjection.lookupTable(schema, "BOOKS").isEmpty(), is(true));

    final Catalog projection =
        CatalogProjectionBuilder.builder(baseline)
            .withOptions(newSchemaCrawlerOptions().withGrepOptions(grepOptions))
            .build();
    assertThat(projection.getTables(schema), is(empty()));
  }

  @Test
  public void getResultsColumns() throws Exception {
    final ResultSet results = mock(ResultSet.class);
    when(results.getMetaData()).thenThrow(SQLException.class);

    assertThrows(
        DatabaseAccessException.class, () -> SchemaCrawlerUtility.getResultsColumns(results));
  }

  @Test
  public void getResultsColumns(final DatabaseConnectionSource connectionSource) throws Exception {
    try (final Connection connection = connectionSource.get();
        final ResultSet results = connection.getMetaData().getCatalogs()) {
      final ResultsColumns resultsColumns = SchemaCrawlerUtility.getResultsColumns(results);
      assertThat(resultsColumns, is(not(nullValue())));
      final String columnsListAsString = resultsColumns.getColumnsListAsString();
      assertThat(
          columnsListAsString,
          is("PUBLIC.INFORMATION_SCHEMA.INFORMATION_SCHEMA_CATALOG_NAME.CATALOG_NAME"));
    }
  }

  @Test
  public void getResultsColumnsClosedResults(final DatabaseConnectionSource connectionSource)
      throws Exception {
    try (final Connection connection = connectionSource.get(); ) {
      final ResultSet results = connection.getMetaData().getCatalogs();
      results.close();

      assertThrows(
          DatabaseAccessException.class, () -> SchemaCrawlerUtility.getResultsColumns(results));
    }
  }
}

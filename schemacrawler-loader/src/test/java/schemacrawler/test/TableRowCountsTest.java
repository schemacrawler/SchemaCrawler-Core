/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static schemacrawler.utility.TableRowCountsUtility.getRowCount;
import static schemacrawler.utility.TableRowCountsUtility.hasRowCount;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import schemacrawler.inclusionrule.RegularExpressionExclusionRule;
import schemacrawler.namedobject.NamedObjectSort;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaInfoLevelBuilder;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.test.utility.DatabaseTestUtility;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.TableRowCountsUtility;
import us.fatehi.test.utility.TestWriter;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.test.utility.extensions.ResolveTestContext;
import us.fatehi.test.utility.extensions.TestContext;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
@ResolveTestContext
public class TableRowCountsTest {

  /** Wraps a connection so that row count queries fail, while everything else works. */
  private static Connection newConnectionFailingRowCounts(final Connection connection) {
    return (Connection)
        Proxy.newProxyInstance(
            TableRowCountsTest.class.getClassLoader(),
            new Class<?>[] {Connection.class},
            (proxy, method, args) -> {
              try {
                final Object result = method.invoke(connection, args);
                if ("createStatement".equals(method.getName())) {
                  return newStatementFailingRowCounts((Statement) result);
                }
                return result;
              } catch (final InvocationTargetException e) {
                throw e.getCause();
              }
            });
  }

  /** Wraps a connection so that the nth close made by the row counts retriever fails. */
  private static Connection newConnectionFailingClose(
      final Connection connection,
      final AtomicInteger retrieverCloseCount,
      final int failingClose) {
    return (Connection)
        Proxy.newProxyInstance(
            TableRowCountsTest.class.getClassLoader(),
            new Class<?>[] {Connection.class},
            (proxy, method, args) -> {
              if ("close".equals(method.getName())
                  && Arrays.stream(Thread.currentThread().getStackTrace())
                      .anyMatch(
                          element -> element.getClassName().endsWith("TableRowCountsRetriever"))
                  && retrieverCloseCount.incrementAndGet() == failingClose) {
                throw new SQLException("Simulated connection close failure");
              }
              try {
                return method.invoke(connection, args);
              } catch (final InvocationTargetException e) {
                throw e.getCause();
              }
            });
  }

  private static Statement newStatementFailingRowCounts(final Statement statement) {
    return (Statement)
        Proxy.newProxyInstance(
            TableRowCountsTest.class.getClassLoader(),
            new Class<?>[] {Statement.class},
            (proxy, method, args) -> {
              if (method.getName().startsWith("execute")
                  && args != null
                  && args.length > 0
                  && args[0] instanceof final String sql
                  && sql.toUpperCase().contains("COUNT(")) {
                throw new SQLException("Simulated row count failure");
              }
              try {
                return method.invoke(statement, args);
              } catch (final InvocationTargetException e) {
                throw e.getCause();
              }
            });
  }

  private static String getRowCountMessage(final long number) {
    if (number <= 0) {
      return "empty";
    }
    return "%,d rows".formatted(number);
  }

  @Test
  public void add() {
    final Table table = new LightTable("table1");

    addRowCountToTable(null, 0);
    assertThat(TableRowCountsUtility.hasRowCount(null), is(false));

    addRowCountToTable(table, 1);
    assertThat(TableRowCountsUtility.hasRowCount(table), is(true));
    assertThat(TableRowCountsUtility.getRowCount(table), is(1L));

    addRowCountToTable(table, 0);
    assertThat(TableRowCountsUtility.hasRowCount(table), is(true));
    assertThat(TableRowCountsUtility.getRowCount(table), is(0L));

    addRowCountToTable(table, -1);
    assertThat(TableRowCountsUtility.hasRowCount(table), is(false));
    assertThat(TableRowCountsUtility.getRowCount(table), is(-1L));
  }

  @Test
  public void rowCountLoadingLeavesEmptyTablesInBaseline(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final SchemaRetrievalOptions schemaRetrievalOptions =
        DatabaseTestUtility.newSchemaRetrievalOptions();
    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();
    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("load-row-counts", true);

    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(
            connectionSource, schemaRetrievalOptions, schemaCrawlerOptions, additionalConfig);

    assertThat(catalog.getTables().stream().allMatch(TableRowCountsUtility::hasRowCount), is(true));
    assertThat(catalog.getTables().stream().anyMatch(table -> getRowCount(table) == 0L), is(true));
  }

  @Test
  @CaptureLogs
  public void rowCountFailureIsLoggedAndSkipped(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) throws Exception {
    final DatabaseConnectionSource failingConnectionSource =
        new DatabaseConnectionSource() {
          @Override
          public void withConnectionInitializer(final Consumer<Connection> connectionInitializer) {
            // No-op
          }

          @Override
          public void close() throws Exception {
            // No-op, since the wrapped connection source is managed by the test
          }

          @Override
          public Connection get() {
            return newConnectionFailingRowCounts(connectionSource.get());
          }

          @Override
          public boolean releaseConnection(final Connection connection) {
            return true;
          }
        };
    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("load-row-counts", true);

    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(
            failingConnectionSource,
            DatabaseTestUtility.newSchemaRetrievalOptions(),
            SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions(),
            additionalConfig);

    // The crawl completes, and the failed counts are logged and skipped
    assertThat(catalog.getTables(), not(empty()));
    assertThat(
        catalog.getTables().stream().noneMatch(TableRowCountsUtility::hasRowCount), is(true));
    assertThat(logs.contains(Level.WARNING, "Could not get count for table"), is(true));
  }

  @Test
  @CaptureLogs
  public void rowCountFirstConnectionFailureIsLoggedAndSkipped(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) throws Exception {
    final Catalog catalog = loadCatalogWithFailingClose(connectionSource, 1);

    // The crawl completes, and the missing connection is logged
    assertThat(catalog.getTables(), not(empty()));
    assertThat(
        catalog.getTables().stream().noneMatch(TableRowCountsUtility::hasRowCount), is(true));
    assertThat(logs.contains(Level.WARNING, "No connection provided"), is(true));
    assertThat(logs.contains(Level.WARNING, "Could not get table row counts"), is(false));
  }

  @Test
  @CaptureLogs
  public void rowCountSecondConnectionFailureIsLoggedAndSkipped(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) throws Exception {
    final Catalog catalog = loadCatalogWithFailingClose(connectionSource, 2);

    // The crawl completes, and the failure to get row counts is logged
    assertThat(catalog.getTables(), not(empty()));
    assertThat(logs.contains(Level.WARNING, "Could not get table row counts"), is(true));
    assertThat(logs.contains(Level.WARNING, "No connection provided"), is(false));
  }

  @Test
  public void rowCounts(
      final TestContext testContext, final DatabaseConnectionSource connectionSource)
      throws Exception {
    final TestWriter testout = new TestWriter();
    try (final TestWriter out = testout) {

      final SchemaRetrievalOptions schemaRetrievalOptions =
          DatabaseTestUtility.newSchemaRetrievalOptions();

      final LimitOptionsBuilder limitOptionsBuilder =
          LimitOptionsBuilder.builder()
              .includeSchemas(new RegularExpressionExclusionRule(".*\\.FOR_LINT"));
      final LoadOptionsBuilder loadOptionsBuilder =
          LoadOptionsBuilder.builder().withSchemaInfoLevel(SchemaInfoLevelBuilder.standard());
      final SchemaCrawlerOptions schemaCrawlerOptions =
          SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
              .withLimitOptions(limitOptionsBuilder.toOptions())
              .withLoadOptions(loadOptionsBuilder.toOptions());

      final Config additionalConfig = ConfigUtility.newConfig();
      additionalConfig.put("load-row-counts", true);

      final Catalog catalog =
          SchemaCrawlerUtility.getCatalog(
              connectionSource, schemaRetrievalOptions, schemaCrawlerOptions, additionalConfig);

      final Schema[] schemas = catalog.getSchemas().toArray(new Schema[0]);
      assertThat("Schema count does not match", schemas, arrayWithSize(5));
      for (final Schema schema : schemas) {
        final Table[] tables = catalog.getTables(schema).toArray(new Table[0]);
        Arrays.sort(tables, NamedObjectSort.alphabetical);
        for (final Table table : tables) {
          assertThat(
              "Table <%s> should have row counts".formatted(table), hasRowCount(table), is(true));
          out.println(
              "%s [%s]"
                  .formatted(
                      table.getFullName(),
                      getRowCountMessage(TableRowCountsUtility.getRowCount(table))));
        }
      }
    }
    assertThat(
        outputOf(testout), hasSameContentAs(classpathResource(testContext.testMethodFullName())));
  }

  private Catalog loadCatalogWithFailingClose(
      final DatabaseConnectionSource connectionSource, final int failingClose) throws Exception {
    final AtomicInteger retrieverCloseCount = new AtomicInteger();
    final DatabaseConnectionSource failingConnectionSource =
        new DatabaseConnectionSource() {
          @Override
          public void withConnectionInitializer(final Consumer<Connection> connectionInitializer) {
            // No-op
          }

          @Override
          public void close() throws Exception {
            // No-op, since the wrapped connection source is managed by the test
          }

          @Override
          public Connection get() {
            return newConnectionFailingClose(
                connectionSource.get(), retrieverCloseCount, failingClose);
          }

          @Override
          public boolean releaseConnection(final Connection connection) {
            return true;
          }
        };
    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("load-row-counts", true);

    return SchemaCrawlerUtility.getCatalog(
        failingConnectionSource,
        DatabaseTestUtility.newSchemaRetrievalOptions(),
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions(),
        additionalConfig);
  }

  private void addRowCountToTable(final Table table, final long rowCount) {
    if (table != null) {
      if (rowCount >= 0) {
        table.setAttribute(TableRowCountsUtility.TABLE_ROW_COUNT_KEY, rowCount);
      } else {
        table.removeAttribute(TableRowCountsUtility.TABLE_ROW_COUNT_KEY);
      }
    }
  }
}

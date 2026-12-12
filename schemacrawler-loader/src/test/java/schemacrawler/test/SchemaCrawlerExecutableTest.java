/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.lang.System.lineSeparator;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.readString;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.ALL_TABLE_COUNT;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;
import static us.fatehi.utility.IOUtility.createTempFilePath;

import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import schemacrawler.filter.CatalogProjectionBuilder;
import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.GrepOptionsBuilder;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptions;
import schemacrawler.tools.options.OutputOptionsBuilder;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class SchemaCrawlerExecutableTest {

  @Test
  public void executable(final DatabaseConnectionSource connectionSource) throws Exception {

    final Path testOutputFile = createTempFilePath("sc", "data");

    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();

    final OutputOptions outputOptions =
        ExecutableTestUtility.newOutputOptions("text", testOutputFile);

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptions);
    executable.setOutputOptions(outputOptions);
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setConnectionSource(connectionSource);
    executable.execute();

    assertThat(
        "Output generated from schemacrawler.test.utility.testcommand.TestCommand"
            + lineSeparator()
            + "TestOptions [testCommandParameter=]"
            + lineSeparator()
            + "Tables: "
            + ALL_TABLE_COUNT
            + lineSeparator(),
        equalTo(readString(testOutputFile, UTF_8)));
    assertThat(executable.toString(), is("test-command"));

    assertThat(executable.getOutputOptions(), is(outputOptions));
    assertThat(executable.getSchemaCrawlerOptions(), is(schemaCrawlerOptions));

    final Catalog catalog = executable.getCatalog();
    assertThat(catalog.getSchemas(), hasSize(6));
    assertThat(catalog.getTables(), hasSize(ALL_TABLE_COUNT));
  }

  @Test
  @WithSystemProperty(key = "SC_WITHOUT_DATABASE_PLUGIN", value = "hsqldb")
  public void executable_bad_command(final DatabaseConnectionSource connectionSource)
      throws Exception {

    final String command1 = "bad-command";
    final SchemaCrawlerExecutable executable1 = new SchemaCrawlerExecutable(command1);
    executable1.setConnectionSource(connectionSource);
    final ExecutionRuntimeException ex1 =
        assertThrows(ExecutionRuntimeException.class, () -> executable1.execute());
    assertThat(ex1.getMessage(), is("Unknown command <" + command1 + ">"));

    final String command2 = "test-command";
    final SchemaCrawlerExecutable executable2 = new SchemaCrawlerExecutable(command2);
    executable2.setConnectionSource(connectionSource);
    final Config config = ConfigUtility.newConfig();
    config.put("return-null", true);
    executable2.setAdditionalConfiguration(config);
    final ExecutionRuntimeException ex2 =
        assertThrows(ExecutionRuntimeException.class, () -> executable2.execute());
    assertThat(ex2.getMessage(), is("Cannot configure command <" + command2 + ">"));
  }

  @Test
  public void executable_options() throws Exception {

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");

    // SchemaCrawler options
    assertThat(executable.getSchemaCrawlerOptions(), is(not(nullValue())));

    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();
    executable.setSchemaCrawlerOptions(schemaCrawlerOptions);
    assertThat(executable.getSchemaCrawlerOptions(), is(sameInstance(schemaCrawlerOptions)));

    executable.setSchemaCrawlerOptions(null);
    assertThat(executable.getSchemaCrawlerOptions(), is(not(nullValue())));
    assertThat(executable.getSchemaCrawlerOptions(), is(not(sameInstance(schemaCrawlerOptions))));

    // // Output options
    assertThat(executable.getOutputOptions(), is(not(nullValue())));

    final OutputOptions outputOptions = OutputOptionsBuilder.newOutputOptions();
    executable.setOutputOptions(outputOptions);
    assertThat(executable.getOutputOptions(), is(sameInstance(outputOptions)));

    executable.setOutputOptions(null);
    assertThat(executable.getOutputOptions(), is(not(nullValue())));
    assertThat(executable.getOutputOptions(), is(not(sameInstance(outputOptions))));

    // Schema retrieval options
    assertThat(executable.getSchemaRetrievalOptions(), is(nullValue()));

    final SchemaRetrievalOptions schemaRetrievalOptions =
        SchemaRetrievalOptionsBuilder.newSchemaRetrievalOptions();
    executable.setSchemaRetrievalOptions(schemaRetrievalOptions);
    assertThat(executable.getSchemaRetrievalOptions(), is(sameInstance(schemaRetrievalOptions)));

    executable.setSchemaRetrievalOptions(null);
    assertThat(executable.getSchemaRetrievalOptions(), is(nullValue()));
    assertThat(
        executable.getSchemaRetrievalOptions(), is(not(sameInstance(schemaRetrievalOptions))));

    // Catalog
    assertThat(executable.getCatalog(), is(nullValue()));

    final Catalog catalog = lightCatalog();
    executable.setCatalog(catalog);
    assertThat(executable.getCatalog(), is(sameInstance(catalog)));

    assertThrows(NullPointerException.class, () -> executable.setCatalog(null));
  }

  @Test
  public void executable_with_settings(final DatabaseConnectionSource connectionSource)
      throws Exception {

    final Path testOutputFile = createTempFilePath("sc", "data");
    final Catalog mockCatalog = lightCatalog();
    final SchemaRetrievalOptions mockSchemaRetrievalOptions =
        SchemaRetrievalOptionsBuilder.newSchemaRetrievalOptions();
    final Config config = ConfigUtility.newConfig();
    config.put("uses-connection", false);

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");

    final OutputOptions outputOptions =
        ExecutableTestUtility.newOutputOptions("text", testOutputFile);

    executable.setOutputOptions(outputOptions);
    executable.setConnectionSource(connectionSource);
    executable.setAdditionalConfiguration(config);
    executable.setCatalog(mockCatalog);
    executable.setSchemaRetrievalOptions(mockSchemaRetrievalOptions);
    executable.execute();

    assertThat(
        "Output generated from schemacrawler.test.utility.testcommand.TestCommand"
            + lineSeparator()
            + "TestOptions [testCommandParameter=]"
            + lineSeparator()
            + "Tables: 0"
            + lineSeparator(),
        equalTo(readString(testOutputFile, UTF_8)));
    assertThat(executable.toString(), is("test-command"));

    assertThat(executable.getCatalog(), is(sameInstance(mockCatalog)));
    assertThat(
        executable.getSchemaRetrievalOptions(), is(sameInstance(mockSchemaRetrievalOptions)));
  }

  @Test
  public void executableBuildsModelFromProjectedCatalog(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final Path testOutputFile = createTempFilePath("sc", "data");
    final SchemaCrawlerOptions options =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withGrepOptions(
                GrepOptionsBuilder.builder()
                    .includeGreppedColumns(new RegularExpressionInclusionRule(".*BOOKAUTHORS.*"))
                    .toOptions());
    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");
    executable.setSchemaCrawlerOptions(options);
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setOutputOptions(ExecutableTestUtility.newOutputOptions("text", testOutputFile));

    executable.setConnectionSource(connectionSource);
    executable.execute();

    assertThat(readString(testOutputFile, UTF_8), containsString("Tables: 1" + lineSeparator()));
    assertThat(executable.getERModel().getTables(), hasSize(1));
    assertThat(executable.getERModel().getTables().iterator().next().getName(), is("BOOKAUTHORS"));
    assertThat(executable.getCatalog().getTables(), hasSize(ALL_TABLE_COUNT));
  }

  @Test
  public void executableCanExplicitlyNarrowAlreadyProjectedCatalog(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final Path testOutputFile = createTempFilePath("sc", "data");
    final Catalog baseline =
        SchemaCrawlerUtility.getCatalog(
            connectionSource,
            schemaRetrievalOptionsDefault,
            SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions(),
            ConfigUtility.newConfig());
    final Catalog projectedCatalog =
        CatalogProjectionBuilder.builder(baseline)
            .withOptions(
                SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
                    .withLimitOptions(
                        LimitOptionsBuilder.builder()
                            .includeTables(Pattern.compile(".*BOOKAUTHORS$"))
                            .toOptions()))
            .build();
    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setCatalog(projectedCatalog);
    executable.setSchemaCrawlerOptions(
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withGrepOptions(
                GrepOptionsBuilder.builder()
                    .includeGreppedColumns(new RegularExpressionInclusionRule(".*NEVER_MATCH.*"))
                    .toOptions()));
    executable.setOutputOptions(ExecutableTestUtility.newOutputOptions("text", testOutputFile));

    executable.setConnectionSource(connectionSource);
    executable.execute();

    assertThat(readString(testOutputFile, UTF_8), containsString("Tables: 0" + lineSeparator()));
    assertThat(executable.getCatalog(), is(projectedCatalog));
  }

  @Test
  public void executableDoesNotProjectAlreadyProjectedCatalogAgain(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final Path testOutputFile = createTempFilePath("sc", "data");
    final SchemaCrawlerOptions options = SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();
    final Catalog baseline =
        SchemaCrawlerUtility.getCatalog(
            connectionSource, schemaRetrievalOptionsDefault, options, ConfigUtility.newConfig());
    final Catalog projectedCatalog =
        CatalogProjectionBuilder.builder(baseline)
            .withOptions(
                SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
                    .withLimitOptions(
                        LimitOptionsBuilder.builder()
                            .includeTables(Pattern.compile(".*BOOKAUTHORS$"))
                            .toOptions()))
            .build();
    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("test-command");
    executable.setSchemaCrawlerOptions(options);
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setCatalog(projectedCatalog);
    executable.setOutputOptions(ExecutableTestUtility.newOutputOptions("text", testOutputFile));

    executable.setConnectionSource(connectionSource);
    executable.execute();

    assertThat(readString(testOutputFile, UTF_8), containsString("Tables: 1" + lineSeparator()));
    assertThat(executable.getCatalog(), is(projectedCatalog));
  }
}

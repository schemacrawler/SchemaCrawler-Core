/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.nio.file.Files.newInputStream;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.READ;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.DatabaseTestUtility.validateSchema;
import static us.fatehi.test.utility.TestUtility.fileHeaderOf;
import static us.fatehi.utility.IOUtility.isFileReadable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.crawl.SchemaCrawler;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.serialization.CatalogModelSerializer;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.IOUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;

@WithTestDatabase
public class CatalogSerializationTest {

  private Catalog catalog;

  @Test
  public void catalogSerializationWithJava(final DatabaseConnectionSource connectionSource)
      throws Exception {

    final Path testOutputFile = IOUtility.createTempFilePath("sc_ermodel_serialization", "ser");
    final DatabaseServerFingerprint beforeFingerprint =
        catalog.getCrawlInfo().getDatabaseServerFingerprint();
    assertThat(beforeFingerprint, is(notNullValue()));
    save(catalog, testOutputFile);
    assertThat("Catalog was not serialized", isFileReadable(testOutputFile), is(true));
    assertThat(fileHeaderOf(testOutputFile), is("ACED"));

    // Deserialize generated JSON file, and assert load
    final Catalog catalogDeserialized = load(testOutputFile);
    validateSchema(catalogDeserialized);
    final DatabaseServerFingerprint afterFingerprint =
        catalogDeserialized.getCrawlInfo().getDatabaseServerFingerprint();
    assertThat(afterFingerprint, is(notNullValue()));
    assertThat(afterFingerprint.fingerprint(), is(beforeFingerprint.fingerprint()));
    assertThat(afterFingerprint.confidence(), is(beforeFingerprint.confidence()));

    // Driver properties may be sensitive, so are not serialized
    assertThat(catalog.getJdbcDriverInfo().getDriverProperties(), is(not(empty())));
    assertThat(catalogDeserialized.getJdbcDriverInfo().getDriverProperties(), is(empty()));
  }

  @Test
  @DisplayName("Serialization keeps the identifier rules and the quoted names")
  public void identifierRulesAreSerialized() throws Exception {

    final Path testOutputFile = IOUtility.createTempFilePath("sc_identifiers", "ser");
    save(catalog, testOutputFile);
    final Catalog catalogDeserialized = load(testOutputFile);

    final Identifiers identifiers = catalog.getCrawlInfo().identifiers();
    final Identifiers identifiersDeserialized = catalogDeserialized.getCrawlInfo().identifiers();
    assertThat(identifiersDeserialized, is(notNullValue()));
    assertThat(
        identifiersDeserialized.getIdentifierQuoteString(),
        is(identifiers.getIdentifierQuoteString()));
    assertThat(
        identifiersDeserialized.isQuoteMixedCaseIdentifiers(),
        is(identifiers.isQuoteMixedCaseIdentifiers()));
    assertThat(identifiersDeserialized.getReservedWords(), is(identifiers.getReservedWords()));
    assertThat(fullNames(catalogDeserialized), is(fullNames(catalog)));
  }

  @BeforeEach
  public void loadCatalog(final Connection connection) {
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
    try {
      catalog = getCatalog(connection, schemaCrawlerOptions);
    } catch (final Exception e) {
      fail("Catalog not loaded", e);
    }
    validateSchema(catalog);
  }

  @Test
  @DisplayName("Names are quoted with the database's quote string after serialization")
  public void quotedNamesAreSerialized(final DatabaseConnectionSource connectionSource)
      throws Exception {

    final SchemaRetrievalOptions schemaRetrievalOptions =
        SchemaRetrievalOptionsBuilder.builder()
            .withIdentifierQuoteString("`")
            .fromConnnection(connectionSource.get())
            .toOptions();
    final Catalog quotedCatalog =
        new SchemaCrawler(
                connectionSource,
                schemaRetrievalOptions,
                schemaCrawlerOptionsWithMaximumSchemaInfoLevel)
            .crawl();
    assertThat(fullNames(quotedCatalog), hasItem(containsString("`Global Counts`")));

    final Path testOutputFile = IOUtility.createTempFilePath("sc_quoted", "ser");
    save(quotedCatalog, testOutputFile);
    final Catalog catalogDeserialized = load(testOutputFile);

    assertThat(fullNames(catalogDeserialized), is(fullNames(quotedCatalog)));
  }

  private Catalog load(final Path file) throws IOException {
    try (final InputStream in = newInputStream(file, READ)) {
      return new CatalogModelSerializer().read(in);
    }
  }

  private void save(final Catalog catalogToSave, final Path file) throws IOException {
    try (final OutputStream out = Files.newOutputStream(file, WRITE, CREATE, TRUNCATE_EXISTING)) {
      new CatalogModelSerializer().write(catalogToSave, out);
    }
  }

  private List<String> fullNames(final Catalog namesCatalog) {
    final List<String> fullNames = new ArrayList<>();
    for (final Table table : namesCatalog.getTables()) {
      fullNames.add(table.getSchema().getFullName());
      fullNames.add(table.getFullName());
      for (final Column column : table.getColumns()) {
        fullNames.add(column.getFullName());
        fullNames.add(column.getColumnDataType().getFullName());
      }
      table.getIndexes().forEach(index -> fullNames.add(index.getFullName()));
      table.getForeignKeys().forEach(foreignKey -> fullNames.add(foreignKey.getFullName()));
      table.getTriggers().forEach(trigger -> fullNames.add(trigger.getFullName()));
    }
    return fullNames;
  }
}

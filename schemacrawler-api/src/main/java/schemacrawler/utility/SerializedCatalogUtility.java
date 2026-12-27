/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility;

import static java.nio.file.Files.newInputStream;
import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;
import schemacrawler.schema.BaseColumn;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import us.fatehi.utility.Utility;
import us.fatehi.utility.UtilityMarker;

@UtilityMarker
public final class SerializedCatalogUtility {

  private static final Logger LOGGER = Logger.getLogger(SerializedCatalogUtility.class.getName());

  private static final Predicate<String> CATALOG_CLASS_NAME =
      Utility.patternsToPredicate(
          "us\\.fatehi\\.utility\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.property\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.database\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.jdbc\\.driver\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.jdbc\\.serverfingerprint\\.[A-Z].*",
          "schemacrawler\\.(schema(crawler)?|crawl)\\.[A-Z].*",
          "schemacrawler\\.filter\\.CatalogProjection",
          "schemacrawler\\.namedobject\\.[A-Z].*",
          "schemacrawler\\.utility\\.[A-Z].*",
          "schemacrawler\\.[A-Z].*");

  public static Catalog deserializeCatalog(final Path offlineDatabasePath) throws IOException {
    final Catalog catalog;
    try (final InputStream inputFileStream =
        new GZIPInputStream(newInputStream(offlineDatabasePath)); ) {
      catalog = readCatalog(inputFileStream);
      LOGGER.log(Level.INFO, () -> "Deserialized catalog from <%s>".formatted(offlineDatabasePath));
    }
    return catalog;
  }

  public static Catalog readCatalog(final InputStream in) {
    requireNonNull(in, "No input stream provided");
    final Catalog catalog = SerializedObjectInputStream.read(in, CATALOG_CLASS_NAME);
    quoteNames(catalog);
    return catalog;
  }

  public static void saveCatalog(final Catalog catalog, final OutputStream out) {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(out, "No output stream provided");
    SerializedObjectInputStream.save(catalog, out);
  }

  private static void quoteName(
      final DatabaseObject databaseObject, final Identifiers identifiers) {
    databaseObject.getSchema().withQuoting(identifiers);
    databaseObject.withQuoting(identifiers);
  }

  /**
   * Quotes full names again after deserialization, by the rules of the crawled database.
   *
   * <p>Full names are derived, so they are not serialized. An object rebuilds its full name on
   * demand, but it has no access to the crawl info, so it uses {@link Identifiers#STANDARD}. Those
   * default rules differ from the database's own rules, for example in the quote string, or in
   * whether mixed-case names need quotes. Without this step, a loaded catalog would not have the
   * same full names as the crawl.
   *
   * <p>This covers the same kinds of object that the crawl quotes. Objects that the crawl does not
   * quote keep the default rules.
   */
  private static void quoteNames(final Catalog catalog) {
    final Identifiers identifiers = catalog.getCrawlInfo().identifiers();

    for (final Schema schema : catalog.getSchemas()) {
      schema.withQuoting(identifiers);
    }
    final List<DatabaseObject> databaseObjects = new ArrayList<>();
    databaseObjects.addAll(catalog.getColumnDataTypes());
    for (final Table table : catalog.getTables()) {
      databaseObjects.add(table);
      databaseObjects.addAll(table.getColumns());
      databaseObjects.addAll(table.getHiddenColumns());
      databaseObjects.addAll(table.getIndexes());
      databaseObjects.addAll(table.getForeignKeys());
      databaseObjects.addAll(table.getTriggers());
    }
    for (final Routine routine : catalog.getRoutines()) {
      databaseObjects.addAll(routine.getParameters());
    }
    databaseObjects.addAll(catalog.getSequences());
    databaseObjects.addAll(catalog.getSynonyms());

    // Some data types, such as arrays, are only known to the columns and parameters
    // that use them
    for (final DatabaseObject databaseObject : List.copyOf(databaseObjects)) {
      if (databaseObject instanceof final BaseColumn<?> column
          && column.getColumnDataType() != null) {
        databaseObjects.add(column.getColumnDataType());
      }
    }

    databaseObjects.forEach(databaseObject -> quoteName(databaseObject, identifiers));
  }

  private SerializedCatalogUtility() {
    // Prevent instantiation
  }
}

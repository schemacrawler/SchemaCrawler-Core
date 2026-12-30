/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import java.util.ArrayList;
import java.util.List;
import schemacrawler.schema.BaseColumn;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

/** Reads and writes a catalog. */
public final class CatalogModelSerializer extends ModelSerializer<Catalog> {

  private static final DeserializationPolicy POLICY =
      DeserializationPolicy.allowing(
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

  public CatalogModelSerializer() {
    super(Catalog.class, POLICY);
  }

  @Override
  protected Catalog restore(final Catalog catalog) {
    quoteNames(catalog);
    return catalog;
  }
}

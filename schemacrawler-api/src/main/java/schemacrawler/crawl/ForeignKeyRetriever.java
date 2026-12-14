/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static java.util.Objects.requireNonNull;
import static schemacrawler.schemacrawler.InformationSchemaKey.FOREIGN_KEYS;
import static schemacrawler.schemacrawler.SchemaInfoMetadataRetrievalStrategy.foreignKeysRetrievalStrategy;
import static schemacrawler.utility.MetaDataUtility.isPartial;
import static us.fatehi.utility.Utility.isBlank;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.namedobject.NamedObjectIndex;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKeyDeferrability;
import schemacrawler.schema.ForeignKeyUpdateRule;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.CrawlOptions;
import schemacrawler.schemacrawler.InformationSchemaViews;
import schemacrawler.schemacrawler.Query;
import schemacrawler.schemacrawler.exceptions.WrappedSQLException;
import us.fatehi.utility.logging.UtilityLogger;
import us.fatehi.utility.string.StringFormat;

/** A retriever uses database metadata to get the details about the database forign keys. */
final class ForeignKeyRetriever extends AbstractRetriever {

  private static final Logger LOGGER = Logger.getLogger(ForeignKeyRetriever.class.getName());

  ForeignKeyRetriever(
      final RetrieverConnection retrieverConnection,
      final MutableCatalog catalog,
      final CrawlOptions options) {
    super(retrieverConnection, catalog, options);
  }

  void retrieveForeignKeys(final NamedObjectIndex<MutableTable> allTables) throws SQLException {
    requireNonNull(allTables, "No tables provided");

    switch (getRetrieverConnection().get(foreignKeysRetrievalStrategy)) {
      case data_dictionary_all -> {
        LOGGER.log(Level.INFO, "Retrieving foreign keys, using fast data dictionary retrieval");
        retrieveForeignKeysFromDataDictionary();
      }
      case data_dictionary_over_schemas -> {
        LOGGER.log(
            Level.INFO,
            "Retrieving foreign keys, using fast data dictionary retrieval over schemas");
        retrieveForeignKeysOverSchemas();
      }
      case metadata -> {
        LOGGER.log(Level.INFO, "Retrieving foreign keys");
        retrieveForeignKeysFromMetadata(allTables);
      }
      default -> LOGGER.log(Level.INFO, "Not retrieving foreign keys");
    }
  }

  private void associateForeignKeyTable(
      final MutableForeignKey foreignKey,
      final Column fkColumn,
      final Column pkColumn,
      final Table fkTable,
      final boolean isFkColumnPartial) {
    if (fkColumn instanceof final MutableColumn column) {
      column.setReferencedColumn(pkColumn);
      column.markAsPartOfForeignKeyRelationship();
      ((MutableTable) fkTable).addForeignKey(foreignKey);
    } else if (isFkColumnPartial) {
      ((ColumnPartial) fkColumn).setReferencedColumn(pkColumn);
      ((TablePartial) fkTable).addForeignKey(foreignKey);
    }
  }

  private boolean associatePrimaryKeyTable(
      final MutableForeignKey foreignKey,
      final Column pkColumn,
      final Table pkTable,
      final boolean isPkColumnPartial) {
    if (pkColumn instanceof MutableColumn) {
      ((MutableTable) pkTable).addForeignKey(foreignKey);
      return true;
    }
    if (isPkColumnPartial) {
      ((TablePartial) pkTable).addForeignKey(foreignKey);
      return true;
    }
    return false;
  }

  private boolean createForeignKey(
      final MetadataResultSet results, final Map<NamedObjectKey, MutableForeignKey> foreignKeys)
      throws SQLException {
    String foreignKeyName = results.getString("FK_NAME");
    LOGGER.log(Level.FINE, new StringFormat("Retrieving foreign key <%s>", foreignKeyName));

    final String pkTableCatalogName = normalizeCatalogName(results.getString("PKTABLE_CAT"));
    final String pkTableSchemaName = normalizeSchemaName(results.getString("PKTABLE_SCHEM"));
    final String pkTableName = results.getString("PKTABLE_NAME");
    final String pkColumnName = results.getString("PKCOLUMN_NAME");

    final String fkTableCatalogName = normalizeCatalogName(results.getString("FKTABLE_CAT"));
    final String fkTableSchemaName = normalizeSchemaName(results.getString("FKTABLE_SCHEM"));
    final String fkTableName = results.getString("FKTABLE_NAME");
    final String fkColumnName = results.getString("FKCOLUMN_NAME");

    final Optional<MutableTable> pkTableOptional =
        lookupTable(pkTableCatalogName, pkTableSchemaName, pkTableName);
    final Optional<MutableTable> fkTableOptional =
        lookupTable(fkTableCatalogName, fkTableSchemaName, fkTableName);
    if (pkTableOptional.isEmpty() && fkTableOptional.isEmpty()) {
      return false;
    }

    final int keySequence = results.getInt("KEY_SEQ", 0);
    final ForeignKeyUpdateRule updateRule =
        results.getEnumFromId("UPDATE_RULE", ForeignKeyUpdateRule.unknown);
    final ForeignKeyUpdateRule deleteRule =
        results.getEnumFromId("DELETE_RULE", ForeignKeyUpdateRule.unknown);
    final ForeignKeyDeferrability deferrability =
        results.getEnumFromId("DEFERRABILITY", ForeignKeyDeferrability.unknown);

    final Column pkColumn =
        lookupOrCreateColumn(pkTableCatalogName, pkTableSchemaName, pkTableName, pkColumnName);
    final Column fkColumn =
        lookupOrCreateColumn(fkTableCatalogName, fkTableSchemaName, fkTableName, fkColumnName);
    if (pkColumn == null || fkColumn == null) {
      return false;
    }

    final boolean isPkColumnPartial = isPartial(pkColumn);
    final boolean isFkColumnPartial = isPartial(fkColumn);
    if (isFkColumnPartial && isPkColumnPartial) {
      return false;
    }

    final Table fkTable = fkColumn.getParent();
    final Table pkTable = pkColumn.getParent();

    markSelfReferencingRelationship(fkTable, pkTable, fkColumn);

    if (isBlank(foreignKeyName)) {
      foreignKeyName = RetrieverUtility.constructForeignKeyName(fkTable, pkTable);
      LOGGER.log(
          Level.CONFIG,
          new StringFormat(
              "Identifying foreign key with blank name: %s from %s --> %s",
              foreignKeyName, fkTable, pkTable));
    }

    final NamedObjectKey fkLookupKey =
        new NamedObjectKey(fkTableCatalogName, fkTableSchemaName, fkTableName, foreignKeyName);
    final ColumnReference columnReference =
        new ImmutableColumnReference(keySequence, fkColumn, pkColumn);

    final MutableForeignKey foreignKey =
        lookupOrCreateForeignKey(fkLookupKey, foreignKeyName, columnReference, foreignKeys);
    foreignKey.withQuoting(getRetrieverConnection().getIdentifiers());

    foreignKey.setUpdateRule(updateRule);
    foreignKey.setDeleteRule(deleteRule);
    foreignKey.setDeferrability(deferrability);
    foreignKey.addAttributesFrom(results.getAttributes());

    associateForeignKeyTable(foreignKey, fkColumn, pkColumn, fkTable, isFkColumnPartial);

    return associatePrimaryKeyTable(foreignKey, pkColumn, pkTable, isPkColumnPartial);
  }

  /**
   * Looks up a column in the database. If the column and table are not found, they are created, and
   * added to the schema. This is prevent foreign key relationships from having a null pointer.
   */
  private Column lookupOrCreateColumn(
      final String catalogName,
      final String schemaName,
      final String tableName,
      final String columnName) {
    return RetrieverUtility.lookupOrCreateColumn(
        catalog, catalogName, schemaName, tableName, columnName);
  }

  private MutableForeignKey lookupOrCreateForeignKey(
      final NamedObjectKey fkLookupKey,
      final String foreignKeyName,
      final ColumnReference columnReference,
      final Map<NamedObjectKey, MutableForeignKey> foreignKeys) {
    final MutableForeignKey foreignKey;
    if (foreignKeys.containsKey(fkLookupKey)) {
      foreignKey = foreignKeys.get(fkLookupKey);
      foreignKey.addColumnReference(columnReference);
    } else {
      foreignKey = new MutableForeignKey(foreignKeyName, columnReference);
      foreignKeys.put(fkLookupKey, foreignKey);
    }
    return foreignKey;
  }

  private void markSelfReferencingRelationship(
      final Table fkTable, final Table pkTable, final Column fkColumn) {
    if (fkTable instanceof final MutableTable mutableFkTable && fkTable.equals(pkTable)) {
      mutableFkTable.markAsSelfReferencing();
      if (fkColumn instanceof final MutableColumn mutableFkColumn) {
        mutableFkColumn.markAsPartOfSelfReferencingRelationship();
      }
    }
  }

  private void retrieveForeignKeysFromDataDictionary() throws WrappedSQLException {
    final InformationSchemaViews informationSchemaViews =
        getRetrieverConnection().getInformationSchemaViews();

    if (!informationSchemaViews.hasQuery(FOREIGN_KEYS)) {
      LOGGER.log(Level.FINE, "Extended foreign keys SQL statement was not provided");
      return;
    }
    final Query fkSql = informationSchemaViews.getQuery(FOREIGN_KEYS);

    final String name = "foreign keys";
    final RetrievalCounts retrievalCounts = new RetrievalCounts(name);
    final Map<NamedObjectKey, MutableForeignKey> foreignKeys = new HashMap<>();
    try (final Connection connection = getRetrieverConnection().getConnection(name);
        final Statement statement = connection.createStatement();
        final MetadataResultSet results =
            new MetadataResultSet(fkSql, statement, getLimitMap()); ) {
      while (results.next()) {
        retrievalCounts.count();
        final boolean added = createForeignKey(results, foreignKeys);
        retrievalCounts.countIfIncluded(added);
      }
    } catch (final SQLException e) {
      throw new WrappedSQLException(
          "Could not retrieve foreign keys from SQL:%n%s".formatted(fkSql), e);
    }
    retrievalCounts.log();
  }

  private void retrieveForeignKeysFromMetadata(final NamedObjectIndex<MutableTable> allTables)
      throws SQLException {
    try (final Connection connection =
        getRetrieverConnection().getConnection("foreign keys from metadata"); ) {
      final DatabaseMetaData metaData = connection.getMetaData();
      final Map<NamedObjectKey, MutableForeignKey> foreignKeys = new ConcurrentHashMap<>();
      final RetrievalCounts retrievalCounts = new RetrievalCounts("foreign keys");
      for (final MutableTable table : allTables.snapshot()) {
        if (table.getTableType().isView()) {
          continue;
        }

        // Get imported foreign keys
        try (final MetadataResultSet results =
            new MetadataResultSet(
                metaData.getImportedKeys(
                    table.getSchema().getCatalogName(),
                    table.getSchema().getName(),
                    table.getName()),
                "DatabaseMetaData::getImportedKeys")) {
          while (results.next()) {
            retrievalCounts.count();
            final boolean added = createForeignKey(results, foreignKeys);
            retrievalCounts.countIfIncluded(added);
          }
        } catch (final SQLException e) {
          new UtilityLogger(LOGGER)
              .logPossiblyUnsupportedSQLFeature(
                  new StringFormat("Could not retrieve foreign keys for table <%s>", table), e);
        }

        // We need to get exported keys as well, since if only a single
        // table is selected, we have not retrieved it's keys that are
        // imported by other tables.
        try (final MetadataResultSet results =
            new MetadataResultSet(
                metaData.getExportedKeys(
                    table.getSchema().getCatalogName(),
                    table.getSchema().getName(),
                    table.getName()),
                "DatabaseMetaData::getExportedKeys")) {
          while (results.next()) {
            retrievalCounts.count();
            final boolean added = createForeignKey(results, foreignKeys);
            retrievalCounts.countIfIncluded(added);
          }
        } catch (final SQLException e) {
          new UtilityLogger(LOGGER)
              .logPossiblyUnsupportedSQLFeature(
                  new StringFormat(
                      "Could not retrieve exported foreign keys for table <%s>", table),
                  e);
        }
      }
      retrievalCounts.log();
    }
  }

  private void retrieveForeignKeysOverSchemas() throws WrappedSQLException {
    final InformationSchemaViews informationSchemaViews =
        getRetrieverConnection().getInformationSchemaViews();

    if (!informationSchemaViews.hasQuery(FOREIGN_KEYS)) {
      LOGGER.log(Level.FINE, "Extended foreign keys SQL statement was not provided");
      return;
    }
    final Query fkSql = informationSchemaViews.getQuery(FOREIGN_KEYS);

    final Map<NamedObjectKey, MutableForeignKey> foreignKeys = new HashMap<>();
    final String name = "foreign keys";
    final RetrievalCounts retrievalCounts = new RetrievalCounts(name);
    for (final Schema schema : getAllSchemas().snapshot()) {
      if (!catalog.hasTables(schema)) {
        continue;
      }
      try (final Connection connection = getRetrieverConnection().getConnection(name);
          final SchemaSetter schemaSetter = new SchemaSetter(connection, schema);
          final Statement statement = connection.createStatement();
          final MetadataResultSet results =
              new MetadataResultSet(fkSql, statement, getLimitMap(schema)); ) {
        while (results.next()) {
          retrievalCounts.count(schema.key());
          final boolean added = createForeignKey(results, foreignKeys);
          retrievalCounts.countIfIncluded(schema.key(), added);
        }
      } catch (final SQLException e) {
        LOGGER.log(
            Level.WARNING,
            e,
            new StringFormat("Could not retrieve foreign keys for schema <%s>", schema));
      }
      retrievalCounts.log(schema.key());
    }
    retrievalCounts.log();
  }
}

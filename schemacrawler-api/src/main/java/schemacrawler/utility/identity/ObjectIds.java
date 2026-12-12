/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static us.fatehi.utility.Utility.isBlank;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.utility.MetaDataUtility;
import us.fatehi.utility.UtilityMarker;

/**
 * Creates identifiers from SchemaCrawler's metadata objects. An identifier is not created for a
 * null object, for an object of a kind that has no identifier, or for an object with no name, and
 * nothing is logged in these cases.
 */
@UtilityMarker
public final class ObjectIds {

  /**
   * Creates the identifier of a column of a constraint or index.
   *
   * @param key Identifier of the constraint or index, may be null
   * @param position Position of the column in the key, counting from 1
   * @return Identifier, or empty if there is no key or the position is below 1
   */
  public static Optional<KeyColumnId> keyColumn(final KeyId key, final int position) {
    if (key == null || position < 1) {
      return Optional.empty();
    }
    return Optional.of(new KeyColumnId(key, position));
  }

  /**
   * Creates the identifier of a catalog.
   *
   * @param catalog Catalog, may be null
   * @return Identifier, or empty if the catalog has no name
   */
  public static Optional<CatalogId> of(final Catalog catalog) {
    if (catalog == null || isBlank(catalog.getName())) {
      return Optional.empty();
    }
    return Optional.of(new CatalogId(catalog.getName()));
  }

  /**
   * Creates the identifier of a table, view, routine, sequence, synonym, column, constraint, index
   * or trigger.
   *
   * @param databaseObject Database object, may be null
   * @return Identifier, or empty if the object has none
   */
  public static Optional<ObjectId> of(final DatabaseObject databaseObject) {
    if (databaseObject == null || isBlank(databaseObject.getName())) {
      return Optional.empty();
    }
    if (databaseObject instanceof final DependantObject<?> dependantObject) {
      return ofDependant(dependantObject);
    }

    final SchemaId schemaId = schemaIdOf(databaseObject.getSchema());
    final String name = databaseObject.getName();
    return switch (MetaDataUtility.getSimpleTypeName(databaseObject)) {
      case table, view -> Optional.of(new TableId(schemaId, name));
      case procedure, function -> Optional.of(new RoutineId(schemaId, name));
      case sequence -> Optional.of(new SequenceId(schemaId, name));
      case synonym -> Optional.of(new SynonymId(schemaId, name));
      default -> Optional.empty();
    };
  }

  /**
   * Creates the identifier of a schema.
   *
   * @param schema Schema, may be null
   * @return Identifier, or empty if the schema has no name
   */
  public static Optional<SchemaId> of(final Schema schema) {
    if (schema == null || isBlank(schema.getName())) {
      return Optional.empty();
    }
    return Optional.of(new SchemaId(schema.getCatalogName(), schema.getName()));
  }

  /** Creates the identifier of a foreign key, with its columns in key sequence order. */
  private static Optional<ObjectId> foreignKeyId(
      final TableId table, final String name, final ForeignKey foreignKey) {
    final List<ColumnId> columns =
        foreignKey.getColumnReferences().stream()
            .sorted(Comparator.comparingInt(ColumnReference::getKeySequence))
            .map(reference -> reference.getForeignKeyColumn().getName())
            .filter(columnName -> !isBlank(columnName))
            .map(columnName -> new ColumnId(table, columnName))
            .toList();
    if (columns.isEmpty()) {
      // A foreign key with no named columns can only be identified by its name
      return Optional.<ObjectId>of(new ConstraintId(table, name));
    }
    return Optional.<ObjectId>of(new ForeignKeyId(table, name, columns));
  }

  private static Optional<ObjectId> ofDependant(final DependantObject<?> dependantObject) {
    // Routine parameters and other children of routines have no identifier
    if (!(dependantObject.getParent() instanceof final Table parent)) {
      return Optional.empty();
    }
    final TableId table = new TableId(schemaIdOf(parent.getSchema()), parent.getName());
    final String name = dependantObject.getName();
    return switch (MetaDataUtility.getSimpleDependantObjectType(dependantObject)) {
      case column -> Optional.of(new ColumnId(table, name));
      case table_reference ->
          dependantObject instanceof final ForeignKey foreignKey
              ? foreignKeyId(table, name, foreignKey)
              : Optional.<ObjectId>of(new ConstraintId(table, name));
      case table_constraint -> Optional.of(new ConstraintId(table, name));
      case index -> Optional.of(new IndexId(table, name));
      case trigger -> Optional.of(new TriggerId(table, name));
      default -> Optional.empty();
    };
  }

  /**
   * Creates the identifier of a schema, which may have a catalog only. A schema that has neither a
   * catalog nor a name gives {@link SchemaId#NO_SCHEMA}.
   */
  private static SchemaId schemaIdOf(final Schema schema) {
    if (schema == null || isBlank(schema.getCatalogName()) && isBlank(schema.getName())) {
      return SchemaId.NO_SCHEMA;
    }
    return new SchemaId(schema.getCatalogName(), schema.getName());
  }

  private ObjectIds() {
    // Prevent instantiation
  }
}

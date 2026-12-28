/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.MetaDataUtility.isSystemGeneratedName;
import static us.fatehi.utility.Utility.isBlank;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableReference;
import us.fatehi.utility.UtilityMarker;

/**
 * Creates identifiers from SchemaCrawler's metadata objects. An identifier is not created for a
 * null object, for an object of a kind that has no identifier, for an object with no name (except a
 * schema), for a system-generated name, or for a name that is not well-formed Unicode, and nothing
 * is logged in these cases.
 */
@UtilityMarker
public final class ObjectIds {

  /**
   * Creates the identifier of a column of a constraint or index.
   *
   * @param key Identifier of the constraint or index, may be null
   * @param columnName Name of the column, may be null
   * @return Identifier, or empty if the key has a system-generated name or the column has no name
   */
  public static Optional<KeyColumnId> keyColumn(final KeyId key, final String columnName) {
    if (key == null
        || isBlank(columnName)
        || isSystemGeneratedName(key.segments().get(key.segments().size() - 1))) {
      return Optional.empty();
    }
    return wellFormed(new KeyColumnId(key, columnName));
  }

  /**
   * Creates the identifier of a table, view, routine, sequence, synonym, column, constraint, index
   * or trigger.
   *
   * @param databaseObject Database object, may be null
   * @return Identifier, or empty if the object has none or its name is system generated
   */
  public static Optional<ObjectId> of(final DatabaseObject databaseObject) {
    if (databaseObject == null
        || isBlank(databaseObject.getName())
        || isSystemGeneratedName(databaseObject.getName())) {
      return Optional.empty();
    }
    if (databaseObject instanceof final DependantObject<?> dependantObject) {
      return ofDependant(dependantObject).flatMap(ObjectIds::wellFormed);
    }

    final SchemaId schemaId = schemaIdOf(databaseObject.getSchema());
    final String name = databaseObject.getName();
    final Optional<ConceptualObjectType> objectType = ConceptualObjectType.of(databaseObject);
    if (objectType.isEmpty()) {
      return Optional.empty();
    }
    final ConceptualObjectType type = IdentifierTypes.of(objectType.get());
    return wellFormed(
        switch (type) {
          case table -> new TableId(schemaId, name);
          case procedure, function, routine ->
              new RoutineId(schemaId, name, ((Routine) databaseObject).getSpecificName(), type);
          case sequence -> new SequenceId(schemaId, name);
          case synonym -> new SynonymId(schemaId, name);
          default -> null;
        });
  }

  /**
   * Creates the identifier of a schema.
   *
   * @param schema Schema, may be null
   * @return Identifier, or empty if the schema is null or has a system-generated name. A schema
   *     with no name has an identifier
   */
  public static Optional<SchemaId> of(final Schema schema) {
    if (schema == null || isSystemGeneratedName(schema.getName())) {
      return Optional.empty();
    }
    return wellFormed(new SchemaId(schema.getCatalogName(), schema.getName()));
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
      return Optional.<ObjectId>of(new ConstraintId(table, name, ConceptualObjectType.foreign_key));
    }
    return Optional.<ObjectId>of(new ForeignKeyId(table, name, columns));
  }

  private static Optional<ObjectId> keyColumnId(final DatabaseObject key, final String columnName) {
    return of(key)
        .filter(KeyId.class::isInstance)
        .map(KeyId.class::cast)
        .flatMap(keyId -> keyColumn(keyId, columnName).map(ObjectId.class::cast));
  }

  private static Optional<ObjectId> ofDependant(final DependantObject<?> dependantObject) {
    if (dependantObject instanceof final IndexColumn indexColumn) {
      return keyColumnId(indexColumn.getIndex(), dependantObject.getName());
    }
    if (dependantObject instanceof final TableConstraintColumn tableConstraintColumn) {
      return keyColumnId(tableConstraintColumn.getTableConstraint(), dependantObject.getName());
    }
    // Routine parameters and other children of routines have no identifier
    if (!(dependantObject.getParent() instanceof final Table parent)) {
      return Optional.empty();
    }
    final TableId table = new TableId(schemaIdOf(parent.getSchema()), parent.getName());
    final String name = dependantObject.getName();
    final Optional<ConceptualObjectType> objectType = ConceptualObjectType.of(dependantObject);
    if (objectType.isEmpty()) {
      // An inferred table reference is identified as a constraint of an unknown kind
      return dependantObject instanceof TableReference
          ? Optional.of(new ConstraintId(table, name, ConceptualObjectType.table_constraint))
          : Optional.empty();
    }
    return switch (objectType.get()) {
      case column -> Optional.of(new ColumnId(table, name));
      case foreign_key ->
          dependantObject instanceof final ForeignKey foreignKey
              ? foreignKeyId(table, name, foreignKey)
              : Optional.of(new ConstraintId(table, name, ConceptualObjectType.foreign_key));
      case primary_key, unique_key, check_constraint, table_constraint ->
          Optional.of(new ConstraintId(table, name, objectType.get()));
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

  /** Gives the identifier only if every name in its path is well-formed Unicode. */
  private static <T extends ObjectId> Optional<T> wellFormed(final T id) {
    if (id == null || !id.segments().stream().allMatch(SegmentEncoder::isWellFormed)) {
      return Optional.empty();
    }
    return Optional.of(id);
  }

  private ObjectIds() {
    // Prevent instantiation
  }
}

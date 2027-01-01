/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsFirst;
import static schemacrawler.namedobject.NamedObjectSort.alphabetical;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.requireNotBlank;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import schemacrawler.namedobject.BuildableDatabaseObjectIndex;
import schemacrawler.namedobject.BuildableDependantObjectIndex;
import schemacrawler.namedobject.BuildableNamedObjectIndex;
import schemacrawler.namedobject.NamedObjectComparators;
import schemacrawler.namedobject.NamedObjectIndex;
import schemacrawler.namedobject.NamedObjectIndexes;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.TableRelationshipType;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;

sealed class MutableTable extends AbstractDatabaseObject implements Table permits MutableView {

  private enum TableAssociationType {
    all,
    exported,
    imported
  }

  @Serial private static final long serialVersionUID = 3257290248802284852L;

  private static final Comparator<MutableTable> TABLE_COMPARATOR =
      Comparator.comparingInt((final MutableTable table) -> table.sortIndex)
          .thenComparing(NamedObjectComparators.TYPED_OBJECT_COMPARATOR)
          .thenComparing(NamedObjectComparators.NAME_THEN_KEY_COMPARATOR);

  private final BuildableDependantObjectIndex<MutableColumn, Table> columns;
  private final BuildableDependantObjectIndex<TableConstraint, Table> constraints;
  private final BuildableDependantObjectIndex<MutableForeignKey, Table> foreignKeys;
  private final BuildableDependantObjectIndex<MutableColumn, Table> hiddenColumns;
  private final BuildableDependantObjectIndex<MutableIndex, Table> indexes;
  // Not saved in snapshots
  private transient BuildableNamedObjectIndex<MutablePrivilege<Table>> privileges;
  private final BuildableDependantObjectIndex<MutableTrigger, Table> triggers;
  private final BuildableDatabaseObjectIndex<DatabaseObject> usedByObjects;
  private MutablePrimaryKey primaryKey;
  private int sortIndex;
  private TableType tableType;
  private boolean isSelfReferencing;
  private String definition;

  MutableTable(final Schema schema, final String name) {
    super(schema, name);
    requireNotBlank(name, "No table name provided");

    columns = NamedObjectIndexes.newBuildableDependantObjectIndex();
    constraints = NamedObjectIndexes.newBuildableDependantObjectIndex();
    foreignKeys = NamedObjectIndexes.newBuildableDependantObjectIndex();
    hiddenColumns = NamedObjectIndexes.newBuildableDependantObjectIndex();
    indexes = NamedObjectIndexes.newBuildableDependantObjectIndex();
    privileges = NamedObjectIndexes.newBuildableNamedObjectIndex();
    triggers = NamedObjectIndexes.newBuildableDependantObjectIndex();
    usedByObjects = NamedObjectIndexes.newBuildableDatabaseObjectIndex();

    // Set default values
    definition = "";
    tableType = TableType.UNKNOWN;
  }

  /**
   * {@inheritDoc}
   *
   * <p>NOTE: compareTo is not compatible with equals. equals compares the full name of a database
   * object, but compareTo uses more fields to define a "natural" sorting order. compareTo may
   * return incorrect results until the object is fully built by SchemaCrawler.
   */
  @Override
  public int compareTo(final NamedObject obj) {
    final int nullComparison = Comparator.nullsFirst(null).compare(this, obj);
    if (nullComparison != 0 || this == obj) {
      return nullComparison;
    }
    final int databaseObjectTypeComparison =
        NamedObjectComparators.DATABASE_OBJECT_SIMPLE_TYPE_COMPARATOR.compare(this, obj);
    if (databaseObjectTypeComparison != 0) {
      return databaseObjectTypeComparison;
    }

    if (obj instanceof final MutableTable table) {
      return TABLE_COMPARATOR.compare(this, table);
    }

    return super.compareTo(obj);
  }

  /** {@inheritDoc} */
  @Override
  public List<Column> getColumns() {
    return List.copyOf(columns.getObjects());
  }

  /** {@inheritDoc} */
  @Override
  public String getDefinition() {
    return definition;
  }

  /** {@inheritDoc} */
  @Override
  public Collection<ForeignKey> getExportedForeignKeys() {
    return getTableReferences(foreignKeys, TableAssociationType.exported);
  }

  /** {@inheritDoc} */
  @Override
  public Collection<ForeignKey> getForeignKeys() {
    return getTableReferences(foreignKeys, TableAssociationType.all);
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Column> getHiddenColumns() {
    return Set.copyOf(hiddenColumns.snapshot());
  }

  @Override
  public Collection<ForeignKey> getImportedForeignKeys() {
    return getTableReferences(foreignKeys, TableAssociationType.imported);
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Index> getIndexes() {
    return List.copyOf(indexes.getObjects());
  }

  /** {@inheritDoc} */
  @Override
  public MutablePrimaryKey getPrimaryKey() {
    return primaryKey;
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Privilege<Table>> getPrivileges() {
    return List.copyOf(privileges.getObjects());
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Table> getRelatedTables(final TableRelationshipType tableRelationshipType) {
    final Set<Table> relatedTables = new HashSet<>();
    if (tableRelationshipType != null && tableRelationshipType != TableRelationshipType.none) {
      final List<MutableForeignKey> foreignKeysList = new ArrayList<>(foreignKeys.snapshot());
      for (final ForeignKey foreignKey : foreignKeysList) {
        for (final ColumnReference columnReference : foreignKey) {
          final Table parentTable = columnReference.getPrimaryKeyColumn().getParent();
          final Table childTable = columnReference.getForeignKeyColumn().getParent();
          switch (tableRelationshipType) {
            case parent:
              if (equals(childTable)) {
                relatedTables.add(parentTable);
              }
              break;
            case child:
              if (equals(parentTable)) {
                relatedTables.add(childTable);
              }
              break;
            default:
              break;
          }
        }
      }
    }

    final List<Table> relatedTablesList = new ArrayList<>(relatedTables);
    relatedTablesList.sort(alphabetical);
    return relatedTablesList;
  }

  /** {@inheritDoc} */
  @Override
  public Collection<TableConstraint> getTableConstraints() {
    return constraints.getObjects();
  }

  /** {@inheritDoc} */
  @Override
  public TableType getTableType() {
    return tableType;
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Trigger> getTriggers() {
    return List.copyOf(triggers.getObjects());
  }

  /** {@inheritDoc} */
  @Override
  public final TableType getType() {
    return getTableType();
  }

  /** {@inheritDoc} */
  @Override
  public Collection<DatabaseObject> getUsedByObjects() {
    return usedByObjects.getObjects();
  }

  @Override
  public final boolean hasDefinition() {
    return !isBlank(definition);
  }

  /** {@inheritDoc} */
  @Override
  public final boolean hasForeignKeys() {
    return !foreignKeys.isEmpty();
  }

  /** {@inheritDoc} */
  @Override
  public final boolean hasIndexes() {
    return !indexes.isEmpty();
  }

  /** {@inheritDoc} */
  @Override
  public final boolean hasPrimaryKey() {
    return getPrimaryKey() != null;
  }

  /** {@inheritDoc} */
  @Override
  public final boolean hasTriggers() {
    return !triggers.isEmpty();
  }

  @Override
  public boolean isSelfReferencing() {
    return isSelfReferencing;
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutablePrimaryKey> lookupAlternateKey(final String name) {
    return Optional.empty();
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutableColumn> lookupColumn(final String name) {
    Optional<MutableColumn> optionalColumn = columns.lookup(this, name);
    if (optionalColumn.isEmpty()) {
      optionalColumn = hiddenColumns.lookup(this, name);
    }
    return optionalColumn;
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutableForeignKey> lookupForeignKey(final String name) {
    return foreignKeys.lookup(this, name);
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutableIndex> lookupIndex(final String name) {
    return indexes.lookup(this, name);
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutablePrivilege<Table>> lookupPrivilege(final String name) {
    if (isBlank(name)) {
      return Optional.empty();
    }
    return privileges.lookup(new NamedObjectKey(name));
  }

  /** {@inheritDoc} */
  @Override
  public Optional<TableConstraint> lookupTableConstraint(final String name) {
    return constraints.lookup(this, name);
  }

  /**
   * Looks up a trigger by name.
   *
   * @param triggerName Trigger name
   * @return Trigger, if found, or null
   */
  @Override
  public Optional<MutableTrigger> lookupTrigger(final String triggerName) {
    return triggers.lookup(this, triggerName);
  }

  final void addColumn(final MutableColumn column) {
    columns.add(column);
  }

  final void addForeignKey(final MutableForeignKey foreignKey) {
    foreignKeys.add(foreignKey);
  }

  final void addHiddenColumn(final MutableColumn column) {
    hiddenColumns.add(column);
  }

  final void addIndex(final MutableIndex index) {
    indexes.add(index);
  }

  final void addPrivilege(final MutablePrivilege<Table> privilege) {
    privileges.add(privilege);
  }

  final void addReferencingObjects(final Collection<DatabaseObject> references) {
    if (references == null || references.isEmpty()) {
      return;
    }
    for (final DatabaseObject reference : references) {
      usedByObjects.add(reference);
    }
  }

  final void addTableConstraint(final TableConstraint tableConstraint) {
    constraints.add(tableConstraint);
  }

  final void addTrigger(final MutableTrigger trigger) {
    triggers.add(trigger);
  }

  final NamedObjectIndex<MutableColumn> getAllColumns() {
    return columns;
  }

  final void markAsSelfReferencing() {
    isSelfReferencing = true;
  }

  final void removeTableConstraint(final TableConstraint tableConstraint) {
    constraints.remove(tableConstraint);
  }

  final void setDefinition(final String definition) {
    if (!hasDefinition() && !isBlank(definition)) {
      this.definition = definition;
    }
  }

  final void setPrimaryKey(final MutablePrimaryKey primaryKey) {
    if (primaryKey != null) {
      this.primaryKey = primaryKey;
    }
  }

  final void setSortIndex(final int sortIndex) {
    this.sortIndex = sortIndex;
  }

  final void setTableType(final TableType tableType) {
    if (tableType == null) {
      this.tableType = TableType.UNKNOWN;
    } else {
      this.tableType = tableType;
    }
  }

  private <R extends TableReference> Collection<R> getTableReferences(
      final NamedObjectIndex<? extends R> tableReferences,
      final TableAssociationType tableAssociationType) {

    final List<R> foreignKeysList = new ArrayList<>(tableReferences.snapshot());
    if (tableAssociationType != null && tableAssociationType != TableAssociationType.all) {
      for (final Iterator<R> iterator = foreignKeysList.iterator(); iterator.hasNext(); ) {
        final R foreignKey = iterator.next();

        final boolean isExportedKey = equals(foreignKey.getReferencedTable());
        if (tableAssociationType == TableAssociationType.exported && !isExportedKey) {
          iterator.remove();
          continue;
        }

        final boolean isImportedKey = equals(foreignKey.getDependentTable());
        if (tableAssociationType == TableAssociationType.imported && !isImportedKey) {
          iterator.remove();
          continue;
        }
      }
    }

    // Sort imported keys (constrained columns) first and then exported keys
    // Note: This comparator assumes the all the foreign keys belong to this table -
    // either imported
    // or exported, and no explicit checks for this are done
    final Comparator<R> fkComparator =
        nullsFirst(
            ((Comparator<R>)
                    (final R one, final R two) -> {
                      final boolean isOneImportedKey = equals(one.getDependentTable());
                      final boolean isTwoImportedKey = equals(two.getDependentTable());

                      if (isOneImportedKey == isTwoImportedKey) {
                        return 0;
                      }
                      if (isOneImportedKey) {
                        return -1;
                      }
                      return 1;
                    })
                .thenComparing(naturalOrder()));
    Collections.sort(foreignKeysList, fkComparator);

    return foreignKeysList;
  }

  @Serial
  private void readObject(final ObjectInputStream in) throws IOException, ClassNotFoundException {
    in.defaultReadObject();
    privileges = NamedObjectIndexes.newBuildableNamedObjectIndex();
  }
}

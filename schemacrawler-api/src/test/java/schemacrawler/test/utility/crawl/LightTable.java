/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableRelationshipType;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;
import schemacrawler.schemacrawler.SchemaReference;

public class LightTable extends AbstractLightDatabaseObject implements Table {

  @Serial private static final long serialVersionUID = -309232480533750613L;

  private final List<Column> columns;
  private final List<Column> hiddenColumns;
  private final Collection<Trigger> triggers;
  private final List<ForeignKey> foreignKeys = new ArrayList<>();
  private final List<ForeignKey> importedForeignKeys = new ArrayList<>();
  private final List<TableConstraint> tableConstraints = new ArrayList<>();
  private final List<Index> indexes = new ArrayList<>();
  private PrimaryKey primaryKey;
  private TableType tableType = new TableType("table");
  private String definition;

  public LightTable(final Schema schema, final String name) {
    super(schema, name);
    columns = new ArrayList<>();
    hiddenColumns = new ArrayList<>();
    triggers = new ArrayList<>();
  }

  public LightTable(final String name) {
    this(new SchemaReference(), name);
  }

  public Column addColumn(final Column column) {
    if (column != null) {
      columns.add(column);
    }
    return column;
  }

  public LightColumn addColumn(final String name) {
    final LightColumn column = LightColumn.newColumn(this, name);
    columns.add(column);
    return column;
  }

  public LightColumn addDataColumn(final String name, final String columnDataTypeName) {
    final LightColumn column = LightColumn.newDataColumn(this, name, columnDataTypeName);
    columns.add(column);
    return column;
  }

  public LightColumn addEnumeratedColumn(final String name) {
    final LightColumn column = LightColumn.newEnumeratedColumn(this, name);
    columns.add(column);
    return column;
  }

  /** Adds a foreign key of the table, which is returned by {@link #getForeignKeys()}. */
  public void addForeignKey(final ForeignKey foreignKey) {
    if (foreignKey != null) {
      foreignKeys.add(foreignKey);
    }
  }

  public LightColumn addGeneratedColumn(final String name) {
    final LightColumn column = LightColumn.newGeneratedColumn(this, name);
    columns.add(column);
    return column;
  }

  public LightColumn addHiddenColumn(final String name) {
    final LightColumn column = LightColumn.newHiddenColumn(this, name);
    hiddenColumns.add(column);
    return column;
  }

  /**
   * Adds a foreign key that refers from this table to another, which is returned by {@link
   * #getImportedForeignKeys()}.
   */
  public void addImportedForeignKey(final ForeignKey foreignKey) {
    if (foreignKey != null) {
      importedForeignKeys.add(foreignKey);
    }
  }

  /** Adds an index of the table, which is returned by {@link #getIndexes()}. */
  public void addIndex(final Index index) {
    if (index != null) {
      indexes.add(index);
    }
  }

  public void addTableConstraint(final TableConstraint tableConstraint) {
    if (tableConstraint != null) {
      tableConstraints.add(tableConstraint);
    }
  }

  public void addTrigger(final Trigger trigger) {
    if (trigger != null) {
      triggers.add(trigger);
    }
  }

  @Override
  public List<Column> getColumns() {
    return List.copyOf(columns);
  }

  @Override
  public String getDefinition() {
    return trimToEmpty(definition);
  }

  @Override
  public Collection<ForeignKey> getExportedForeignKeys() {
    return List.of();
  }

  @Override
  public Collection<ForeignKey> getForeignKeys() {
    return List.copyOf(foreignKeys);
  }

  @Override
  public Collection<Column> getHiddenColumns() {
    return Set.copyOf(hiddenColumns);
  }

  @Override
  public Collection<ForeignKey> getImportedForeignKeys() {
    return List.copyOf(importedForeignKeys);
  }

  @Override
  public Collection<Index> getIndexes() {
    return List.copyOf(indexes);
  }

  @Override
  public PrimaryKey getPrimaryKey() {
    return primaryKey;
  }

  @Override
  public Collection<Privilege<Table>> getPrivileges() {
    return List.of();
  }

  @Override
  public Collection<Table> getRelatedTables(final TableRelationshipType tableRelationshipType) {
    return List.of();
  }

  @Override
  public Collection<TableConstraint> getTableConstraints() {
    return List.copyOf(tableConstraints);
  }

  @Override
  public TableType getTableType() {
    return tableType;
  }

  @Override
  public Collection<Trigger> getTriggers() {
    return List.copyOf(triggers);
  }

  @Override
  public TableType getType() {
    return getTableType();
  }

  @Override
  public Collection<DatabaseObject> getUsedByObjects() {
    return List.of();
  }

  @Override
  public boolean hasDefinition() {
    return false;
  }

  @Override
  public boolean hasForeignKeys() {
    return !foreignKeys.isEmpty();
  }

  @Override
  public boolean hasIndexes() {
    return !indexes.isEmpty();
  }

  @Override
  public boolean hasPrimaryKey() {
    return primaryKey != null;
  }

  @Override
  public boolean hasTriggers() {
    return !triggers.isEmpty();
  }

  @Override
  public boolean isSelfReferencing() {
    return false;
  }

  @Override
  public <A extends PrimaryKey> Optional<A> lookupAlternateKey(final String name) {
    return Optional.empty();
  }

  @Override
  public <C extends Column> Optional<C> lookupColumn(final String name) {
    for (final Column column : columns) {
      if (column.getName().equals(name)) {
        return (Optional<C>) Optional.of(column);
      }
    }
    return Optional.empty();
  }

  @Override
  public <F extends ForeignKey> Optional<F> lookupForeignKey(final String name) {
    return Optional.empty();
  }

  @Override
  public <I extends Index> Optional<I> lookupIndex(final String name) {
    return Optional.empty();
  }

  @Override
  public <P extends Privilege<Table>> Optional<P> lookupPrivilege(final String name) {
    return Optional.empty();
  }

  @Override
  public <C extends TableConstraint> Optional<C> lookupTableConstraint(final String name) {
    return Optional.empty();
  }

  @Override
  public <T extends Trigger> Optional<T> lookupTrigger(final String name) {
    return Optional.empty();
  }

  public void setDefinition(final String definition) {
    this.definition = definition;
  }

  public void setPrimaryKey(final PrimaryKey primaryKey) {
    this.primaryKey = primaryKey;
  }

  public void setTableType(final TableType tableType) {
    this.tableType = requireNonNull(tableType, "No table type provided");
  }
}

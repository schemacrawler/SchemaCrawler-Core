/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static java.util.Objects.requireNonNull;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.ForeignKeyDeferrability;
import schemacrawler.schema.ForeignKeyUpdateRule;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;

public class LightForeignKey extends AbstractLightDatabaseObject implements ForeignKey {

  @Serial private static final long serialVersionUID = -5359990477303202179L;

  private final Table fkTable;
  private final Table pkTable;
  private final List<ColumnReference> columnReferences = new ArrayList<>();
  private ForeignKeyDeferrability deferrability = ForeignKeyDeferrability.unknown;
  private ForeignKeyUpdateRule deleteRule = ForeignKeyUpdateRule.unknown;
  private ForeignKeyUpdateRule updateRule = ForeignKeyUpdateRule.unknown;
  private boolean optional;

  public LightForeignKey(final String name, final Column fkColumn, final Column pkColumn) {
    super(requireNonNull(fkColumn, "No foreign key column provided").getSchema(), name);
    fkTable = fkColumn.getParent();
    pkTable = pkColumn.getParent();
    columnReferences.add(new LightColumnReference(fkColumn, pkColumn));
  }

  /**
   * Creates a foreign key with no column references, which may have no name. Columns are added with
   * {@link #addColumnReference(Column, Column)}.
   */
  public LightForeignKey(final String name, final Table fkTable, final Table pkTable) {
    super(fkTable.getSchema(), name, false);
    this.fkTable = fkTable;
    this.pkTable = pkTable;
  }

  /**
   * Adds a pair of columns, with the next key sequence, counting from 1.
   *
   * @param fkColumn Referencing column
   * @param pkColumn Referenced column
   * @return This foreign key
   */
  public LightForeignKey addColumnReference(final Column fkColumn, final Column pkColumn) {
    columnReferences.add(new LightColumnReference(fkColumn, pkColumn, columnReferences.size() + 1));
    return this;
  }

  @Override
  public int compareTo(final NamedObject o) {
    return getFullName().compareTo(o.getFullName());
  }

  @Override
  public List<ColumnReference> getColumnReferences() {
    return List.copyOf(columnReferences);
  }

  @Override
  public List<TableConstraintColumn> getConstrainedColumns() {
    return List.of();
  }

  @Override
  public ForeignKeyDeferrability getDeferrability() {
    return deferrability;
  }

  @Override
  public String getDefinition() {
    return null;
  }

  @Override
  public ForeignKeyUpdateRule getDeleteRule() {
    return deleteRule;
  }

  @Override
  public Table getForeignKeyTable() {
    return fkTable;
  }

  @Override
  public Table getParent() {
    return fkTable;
  }

  @Override
  public Table getPrimaryKeyTable() {
    return pkTable;
  }

  @Override
  public Schema getSchema() {
    return fkTable.getSchema();
  }

  @Override
  public String getShortName() {
    return getName();
  }

  @Override
  public TableConstraintType getType() {
    return TableConstraintType.foreign_key;
  }

  @Override
  public ForeignKeyUpdateRule getUpdateRule() {
    return updateRule;
  }

  @Override
  public boolean hasDefinition() {
    return false;
  }

  @Override
  public boolean isDeferrable() {
    return deferrability == ForeignKeyDeferrability.initiallyDeferred
        || deferrability == ForeignKeyDeferrability.initiallyImmediate;
  }

  @Override
  public boolean isInitiallyDeferred() {
    return deferrability == ForeignKeyDeferrability.initiallyDeferred;
  }

  @Override
  public boolean isOptional() {
    return optional;
  }

  @Override
  public boolean isParentPartial() {
    return false;
  }

  @Override
  public boolean isSelfReferencing() {
    return fkTable.equals(pkTable);
  }

  @Override
  public Iterator<ColumnReference> iterator() {
    return getColumnReferences().iterator();
  }

  public void setDeferrability(final ForeignKeyDeferrability deferrability) {
    this.deferrability = requireNonNull(deferrability, "No deferrability provided");
  }

  public void setDeleteRule(final ForeignKeyUpdateRule deleteRule) {
    this.deleteRule = requireNonNull(deleteRule, "No delete rule provided");
  }

  public void setOptional(final boolean optional) {
    this.optional = optional;
  }

  public void setUpdateRule(final ForeignKeyUpdateRule updateRule) {
    this.updateRule = requireNonNull(updateRule, "No update rule provided");
  }

  @Override
  public void withQuoting(final Identifiers identifiers) {}

  /**
   * Qualifies the full name of this foreign key by its table, instead of its schema.
   *
   * @return This foreign key
   */
  public LightForeignKey withTableQualifiedName() {
    qualifyNameWith(fkTable);
    return this;
  }
}

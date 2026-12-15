/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.PartialDatabaseObject;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableRelationshipType;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.schemacrawler.exceptions.NotLoadedException;

/**
 * A light table that is not fully loaded, like the table that a foreign key references when a limit
 * rule excluded that table from the crawl. It has a name, a schema and the columns that were added
 * to it, which stand for the referenced columns. Everything else that needs the metadata of the
 * table fails with a {@link NotLoadedException}, as it does for a real partial table.
 */
public class LightTablePartial extends LightTable implements PartialDatabaseObject {

  @Serial private static final long serialVersionUID = -2915504083162748820L;

  public LightTablePartial(final Schema schema, final String name) {
    super(schema, name);
    setTableType(TableType.UNKNOWN);
  }

  public LightTablePartial(final String name) {
    this(new SchemaReference(), name);
  }

  @Override
  public List<Column> getColumns() {
    throw new NotLoadedException(this);
  }

  @Override
  public String getDefinition() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<ForeignKey> getExportedForeignKeys() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<ForeignKey> getForeignKeys() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<Column> getHiddenColumns() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<ForeignKey> getImportedForeignKeys() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<Index> getIndexes() {
    throw new NotLoadedException(this);
  }

  @Override
  public PrimaryKey getPrimaryKey() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<Privilege<Table>> getPrivileges() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<Table> getRelatedTables(final TableRelationshipType tableRelationshipType) {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<TableConstraint> getTableConstraints() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<Trigger> getTriggers() {
    throw new NotLoadedException(this);
  }

  @Override
  public Collection<DatabaseObject> getUsedByObjects() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean hasDefinition() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean hasForeignKeys() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean hasIndexes() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean hasPrimaryKey() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean hasTriggers() {
    throw new NotLoadedException(this);
  }

  @Override
  public boolean isSelfReferencing() {
    throw new NotLoadedException(this);
  }

  @Override
  public <A extends PrimaryKey> Optional<A> lookupAlternateKey(final String name) {
    throw new NotLoadedException(this);
  }

  @Override
  public <F extends ForeignKey> Optional<F> lookupForeignKey(final String name) {
    throw new NotLoadedException(this);
  }

  @Override
  public <I extends Index> Optional<I> lookupIndex(final String name) {
    throw new NotLoadedException(this);
  }

  @Override
  public <P extends Privilege<Table>> Optional<P> lookupPrivilege(final String name) {
    throw new NotLoadedException(this);
  }

  @Override
  public <C extends TableConstraint> Optional<C> lookupTableConstraint(final String name) {
    throw new NotLoadedException(this);
  }

  @Override
  public <T extends Trigger> Optional<T> lookupTrigger(final String name) {
    throw new NotLoadedException(this);
  }
}

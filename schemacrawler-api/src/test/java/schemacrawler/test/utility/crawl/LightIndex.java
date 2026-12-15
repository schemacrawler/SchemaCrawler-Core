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
import java.util.Optional;
import schemacrawler.schema.Column;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.IndexType;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Table;

/**
 * A light index, which has a table and a name, which may be blank, and holds the columns added to
 * it.
 */
public class LightIndex extends AbstractLightDatabaseObject implements Index {

  @Serial private static final long serialVersionUID = 1L;

  private final Table table;
  private final List<IndexColumn> columns = new ArrayList<>();
  private IndexType indexType = IndexType.unknown;
  private boolean unique;

  public LightIndex(final Table table, final String name) {
    super(table.getSchema(), name, false);
    this.table = table;
  }

  /**
   * Adds a column to the index, at the next ordinal position, counting from 1.
   *
   * @param column Column of the table
   * @return This index
   */
  public LightIndex addColumn(final Column column) {
    columns.add(new LightIndexColumn(column, columns.size() + 1, this));
    return this;
  }

  @Override
  public long getCardinality() {
    return 0;
  }

  @Override
  public List<IndexColumn> getColumns() {
    return List.copyOf(columns);
  }

  @Override
  public String getDefinition() {
    return "";
  }

  @Override
  public String getFilterCondition() {
    return null;
  }

  @Override
  public IndexType getIndexType() {
    return indexType;
  }

  @Override
  public long getPages() {
    return 0;
  }

  @Override
  public Table getParent() {
    return table;
  }

  @Override
  public String getShortName() {
    return getName();
  }

  @Override
  public IndexType getType() {
    return getIndexType();
  }

  @Override
  public boolean hasDefinition() {
    return false;
  }

  @Override
  public boolean hasFilterCondition() {
    return false;
  }

  @Override
  public boolean isParentPartial() {
    return false;
  }

  @Override
  public boolean isPrimaryKeyIndex() {
    return false;
  }

  @Override
  public boolean isUnique() {
    return unique;
  }

  @Override
  public Iterator<IndexColumn> iterator() {
    return getColumns().iterator();
  }

  @Override
  public NamedObjectKey key() {
    return table.key().with(getName());
  }

  @Override
  public <C extends IndexColumn> Optional<C> lookupColumn(final String name) {
    for (final IndexColumn column : columns) {
      if (column.getName().equals(name)) {
        return (Optional<C>) Optional.of(column);
      }
    }
    return Optional.empty();
  }

  public void setIndexType(final IndexType indexType) {
    this.indexType = requireNonNull(indexType, "No index type provided");
  }

  public void setUnique(final boolean unique) {
    this.unique = unique;
  }

  /**
   * Qualifies the full name of this index by its table, instead of its schema.
   *
   * @return This index
   */
  public LightIndex withTableQualifiedName() {
    qualifyNameWith(table);
    return this;
  }
}

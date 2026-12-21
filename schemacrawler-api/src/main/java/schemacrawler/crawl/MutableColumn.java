/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static us.fatehi.utility.Utility.isBlank;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import schemacrawler.namedobject.BuildableNamedObjectIndex;
import schemacrawler.namedobject.NamedObjectIndexes;
import schemacrawler.schema.Column;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Table;

/**
 * Represents a column in a database table or routine. Created from metadata returned by a JDBC
 * call.
 */
final class MutableColumn extends AbstractColumn<Table> implements Column {

  @Serial private static final long serialVersionUID = 6205183471957261804L;

  private final BuildableNamedObjectIndex<MutablePrivilege<Column>> privileges;
  private String defaultValue;
  private boolean isAutoIncremented;
  private boolean isGenerated;
  private boolean isHidden;
  private boolean isPartOfForeignKey;
  private boolean isPartOfIndex;
  private boolean isPartOfPrimaryKey;
  private boolean isPartOfUniqueIndex;
  private boolean isPartOfSelfReferencingRelationship;
  private Column referencedColumn;

  MutableColumn(final Table parent, final String name) {
    super(new TablePointer(parent), name);
    privileges = NamedObjectIndexes.newBuildableNamedObjectIndex();
  }

  /** {@inheritDoc} */
  @Override
  public String getDefaultValue() {
    return defaultValue;
  }

  /** {@inheritDoc} */
  @Override
  public Collection<Privilege<Column>> getPrivileges() {
    return List.copyOf(privileges.getObjects());
  }

  /** {@inheritDoc} */
  @Override
  @Deprecated(since = "18.1.0", forRemoval = true)
  @SuppressWarnings("removal")
  public Column getReferencedColumn() {
    return referencedColumn;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isAutoIncremented() {
    return isAutoIncremented;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isGenerated() {
    return isGenerated;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isHidden() {
    return isHidden;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isPartOfForeignKey() {
    return isPartOfForeignKey;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isPartOfIndex() {
    return isPartOfIndex;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isPartOfPrimaryKey() {
    return isPartOfPrimaryKey;
  }

  @Override
  public boolean isPartOfSelfReferencingRelationship() {
    return isPartOfSelfReferencingRelationship;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isPartOfUniqueIndex() {
    return isPartOfUniqueIndex;
  }

  /** {@inheritDoc} */
  @Override
  public Optional<MutablePrivilege<Column>> lookupPrivilege(final String name) {
    if (isBlank(name)) {
      return Optional.empty();
    }
    return privileges.lookup(new NamedObjectKey(name));
  }

  void addPrivilege(final MutablePrivilege<Column> privilege) {
    privileges.add(privilege);
  }

  void markAsPartOfForeignKeyRelationship() {
    isPartOfForeignKey = true;
  }

  void markAsPartOfIndex() {
    isPartOfIndex = true;
  }

  void markAsPartOfPrimaryKey() {
    isPartOfPrimaryKey = true;
  }

  void markAsPartOfSelfReferencingRelationship() {
    isPartOfSelfReferencingRelationship = true;
  }

  void markAsPartOfUniqueIndex() {
    isPartOfUniqueIndex = true;
  }

  void setAutoIncremented(final boolean isAutoIncremented) {
    this.isAutoIncremented = isAutoIncremented;
  }

  void setDefaultValue(final String defaultValue) {
    this.defaultValue = defaultValue;
  }

  void setGenerated(final boolean isGenerated) {
    this.isGenerated = isGenerated;
  }

  void setHidden(final boolean isHidden) {
    this.isHidden = isHidden;
  }

  void setReferencedColumn(final Column referencedColumn) {
    this.referencedColumn = referencedColumn;
  }
}

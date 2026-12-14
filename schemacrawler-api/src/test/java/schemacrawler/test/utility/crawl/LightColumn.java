/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static java.util.Objects.requireNonNull;
import static schemacrawler.test.utility.crawl.LightColumnDataTypeUtility.columnDataType;
import static schemacrawler.test.utility.crawl.LightColumnDataTypeUtility.enumColumnDataType;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

public class LightColumn extends AbstractLightDatabaseObject implements Column {

  @Serial private static final long serialVersionUID = -1931193814458050468L;

  protected static LightColumn newColumn(final Table parent, final String name) {
    return new LightColumn(
        parent, name, columnDataType("INTEGER"), /* isHidden */ false, /* isGenerated */ false);
  }

  protected static LightColumn newDataColumn(
      final Table parent, final String name, final String columnDataTypeName) {
    return new LightColumn(
        parent,
        name,
        columnDataType(columnDataTypeName), /* isHidden */
        false, /* isGenerated */
        false);
  }

  protected static LightColumn newEnumeratedColumn(final Table parent, final String name) {
    return new LightColumn(
        parent, name, enumColumnDataType(), /* isHidden */ false, /* isGenerated */ false);
  }

  protected static LightColumn newGeneratedColumn(final Table parent, final String name) {
    return new LightColumn(
        parent, name, columnDataType("DATA_TYPE"), /* isHidden */ false, /* isGenerated */ true);
  }

  protected static LightColumn newHiddenColumn(final Table parent, final String name) {
    return new LightColumn(
        parent, name, columnDataType("DATA_TYPE"), /* isHidden */ true, /* isGenerated */ false);
  }

  private final Table parent;
  private final ColumnDataType columnDataType;
  private final boolean isHidden;
  private final boolean isGenerated;
  private boolean partOfPrimaryKey = true;
  private boolean partOfForeignKey;
  private boolean partOfUniqueIndex = true;

  private LightColumn(
      final Table parent,
      final String name,
      final ColumnDataType columnDataType,
      final boolean isHidden,
      final boolean isGenerated) {
    super(parent.getSchema(), name);
    this.parent = parent;
    this.columnDataType = requireNonNull(columnDataType, "No column data type provided");
    this.isHidden = isHidden;
    this.isGenerated = isGenerated;
  }

  @Override
  public ColumnDataType getColumnDataType() {
    return columnDataType;
  }

  @Override
  public int getDecimalDigits() {
    return 0;
  }

  @Override
  public String getDefaultValue() {
    return null;
  }

  @Override
  public String getFullName() {
    final StringBuilder buffer = new StringBuilder();
    buffer.append(parent.getFullName()).append(".").append(getName());
    return buffer.toString();
  }

  @Override
  public int getOrdinalPosition() {
    return 0;
  }

  @Override
  public Table getParent() {
    return parent;
  }

  @Override
  public Collection<Privilege<Column>> getPrivileges() {
    return List.of();
  }

  @Override
  @Deprecated(since = "18.1.0", forRemoval = true)
  @SuppressWarnings("removal")
  public Column getReferencedColumn() {
    return null;
  }

  @Override
  public Schema getSchema() {
    return parent.getSchema();
  }

  @Override
  public String getShortName() {
    return getName();
  }

  @Override
  public int getSize() {
    return 0;
  }

  @Override
  public ColumnDataType getType() {
    return getColumnDataType();
  }

  @Override
  public String getWidth() {
    return "";
  }

  @Override
  public boolean isAutoIncremented() {
    return false;
  }

  @Override
  public boolean isColumnDataTypeKnown() {
    return true;
  }

  @Override
  public boolean isGenerated() {
    return isGenerated;
  }

  @Override
  public boolean isHidden() {
    return isHidden;
  }

  @Override
  public boolean isNullable() {
    return false;
  }

  @Override
  public boolean isParentPartial() {
    return false;
  }

  @Override
  public boolean isPartOfForeignKey() {
    return partOfForeignKey;
  }

  @Override
  public boolean isPartOfIndex() {
    return false;
  }

  @Override
  public boolean isPartOfPrimaryKey() {
    return partOfPrimaryKey;
  }

  @Override
  public boolean isPartOfSelfReferencingRelationship() {
    return false;
  }

  @Override
  public boolean isPartOfUniqueIndex() {
    return partOfUniqueIndex;
  }

  @Override
  public NamedObjectKey key() {
    return parent.key().with(getName());
  }

  @Override
  public <P extends Privilege<Column>> Optional<P> lookupPrivilege(final String name) {
    return Optional.empty();
  }

  public void setPartOfForeignKey(final boolean partOfForeignKey) {
    this.partOfForeignKey = partOfForeignKey;
  }

  public void setPartOfPrimaryKey(final boolean partOfPrimaryKey) {
    this.partOfPrimaryKey = partOfPrimaryKey;
  }

  public void setPartOfUniqueIndex(final boolean partOfUniqueIndex) {
    this.partOfUniqueIndex = partOfUniqueIndex;
  }

  @Override
  public String toString() {
    return getFullName();
  }

  @Override
  public void withQuoting(final Identifiers identifiers) {
    // No-op
  }
}

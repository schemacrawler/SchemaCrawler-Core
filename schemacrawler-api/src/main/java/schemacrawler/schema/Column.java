/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schema;

import java.util.Collection;
import java.util.Optional;

/** Represents a column in a database table or routine. */
public interface Column extends BaseColumn<Table> {

  /**
   * Gets the default data value for the column.
   *
   * @return Default data value for the column
   */
  String getDefaultValue();

  /**
   * Gets the list of privileges for the column.
   *
   * @return Privileges for the column
   */
  Collection<Privilege<Column>> getPrivileges();

  /**
   * Referenced column if this column is part of a foreign key, null otherwise. A column can be part
   * of more than one foreign key, in which case this is the referenced column of one of them, the
   * last one retrieved.
   *
   * @return Referenced column
   * @deprecated A column can reference more than one column, by being part of more than one foreign
   *     key. Use {@link schemacrawler.utility.MetaDataUtility#getImportedForeignKeys(Column)}, or
   *     {@link Table#getImportedForeignKeys()} with {@link ColumnReference}, for the foreign key
   *     column mappings.
   */
  @Deprecated(since = "18.1.0", forRemoval = true)
  Column getReferencedColumn();

  /**
   * Checks whether there is a default data value for the column.
   *
   * @return Whether there is a default data value
   */
  default boolean hasDefaultValue() {
    return getDefaultValue() != null;
  }

  /**
   * True if this column is not a primary or foreign key, but an attribute of an entity.
   *
   * @return If the column is an entity attribute
   */
  default boolean isAttribute() {
    return !isPartOfPrimaryKey() && !isPartOfForeignKey();
  }

  /**
   * True if this column is auto-incremented.
   *
   * @return If the column is auto-incremented
   */
  boolean isAutoIncremented();

  /**
   * True if this column is a generated column.
   *
   * @return If the column is a generated column
   */
  boolean isGenerated();

  /**
   * True if this column is a hidden column.
   *
   * @return If the column is a hidden column
   */
  boolean isHidden();

  /**
   * True if this column is part of a foreign key.
   *
   * @return If the column is part of a foreign key
   */
  boolean isPartOfForeignKey();

  /**
   * True if this column is part of an index.
   *
   * @return If the column is part of an index
   */
  boolean isPartOfIndex();

  /**
   * True if this column is a part of primary key.
   *
   * @return If the column is a part of primary key
   */
  boolean isPartOfPrimaryKey();

  /**
   * True if this column is part of a foreign key that references the same table.
   *
   * @return If the column is part of a self-referencing relationship
   */
  boolean isPartOfSelfReferencingRelationship();

  /**
   * True if this column is part of an unique index.
   *
   * @return If the column is part of an unique index
   */
  boolean isPartOfUniqueIndex();

  /**
   * True if this column is participates in a primary or foreign key, or an index.
   *
   * @return If the column is significant because it is part of a key or index
   */
  default boolean isSignificant() {
    return isPartOfPrimaryKey() || isPartOfForeignKey() || isPartOfIndex();
  }

  /**
   * Gets a privilege by unqualified name.
   *
   * @param name Unqualified name
   * @return Privilege.
   */
  <P extends Privilege<Column>> Optional<P> lookupPrivilege(String name);
}

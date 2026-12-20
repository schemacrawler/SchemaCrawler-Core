/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import schemacrawler.inclusionrule.InclusionRule;
import schemacrawler.inclusionrule.InclusionRuleWithRegularExpression;
import schemacrawler.schema.BaseColumn;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Function;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.JavaSqlTypeGroup;
import schemacrawler.schema.KeyColumn;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.PartialDatabaseObject;
import schemacrawler.schema.Privilege;
import schemacrawler.schema.Procedure;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Sequence;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.Trigger;
import schemacrawler.schema.TypedObject;
import us.fatehi.utility.Utility;
import us.fatehi.utility.UtilityMarker;

@UtilityMarker
public final class MetaDataUtility {

  public enum SimpleDatabaseObjectType {
    unknown,
    table,
    view,
    procedure,
    function,
    synonym,
    sequence;
  }

  public enum SimpleDependantObjectType {
    key_column,
    column,
    index,
    table_reference,
    table_constraint,
    privilege,
    trigger,
    unknown;
  }

  private static final Predicate<String> SYSTEM_GENERATED_NAME_PATTERNS =
      Utility.patternsToPredicate(
          "INTEG_[0-9]+", // Firebird
          "CONSTRAINT_[A-Z0-9]+", // H2
          "SYS_(?:[FP]K|CT)_[0-9]{5}", // HSQLDB
          "RDB\\$[A-Z]*[0-9]+", // Firebird
          "SQL[0-9]{15}", // DB2
          ".+_ibfk_1", // MySQL, MariaDB
          "\\d+", // MariaDB 12.1+
          "SYS_C.+", // Oracle
          ".+_[pf]key", // PostgreSQL
          ".+_not_null", // PostgreSQL
          "(FK__[^_]+__[^_]+__[A-Z0-9]+|PK__[^_]+__[A-Z0-9]+|IDX_[^_]+_[^_]+)", // SQL Server
          "SCHCRWLR_[A-Z0-9]{8}_[A-Z0-9]{8}", // SchemaCrawler
          // Columns that the database engine adds or reserves, in any letter case
          "(?i)(rowguid|msrepl_tran_version)", // SQL Server
          "(?i)(rowid|SYS_NC.+)", // Oracle
          "(?i)(ctid|xmin|xmax|cmin|cmax|tableoid|oid)", // PostgreSQL
          "(?i)(_rowid_)", // SQLite, DB2
          "(?i)(db_row_id)"); // MySQL

  /**
   * Gets a comma-separated list of columns for an index.
   *
   * @param index Index
   * @param identifiers Identifier quoting strategy
   * @return Comma-separated list of columns
   */
  public static String getColumnsListAsString(final Index index, final Identifiers identifiers) {

    requireNonNull(index, "No index provided");
    requireNonNull(identifiers, "No identifier quoting strategy provided");

    final List<IndexColumn> columns = index.getColumns();
    return joinColumns(columns, false, identifiers);
  }

  /**
   * Gets a comma-separated list of columns for an index.
   *
   * @param tableConstraint Table constraint
   * @param identifiers Identifier quoting strategy
   * @return Comma-separated list of columns
   */
  public static String getColumnsListAsString(
      final TableConstraint tableConstraint, final Identifiers identifiers) {

    requireNonNull(tableConstraint, "No table constraint provided");
    requireNonNull(identifiers, "No identifier quoting strategy provided");

    final List<TableConstraintColumn> columns = tableConstraint.getConstrainedColumns();
    return joinColumns(columns, false, identifiers);
  }

  /**
   * Gets the foreign keys that a column is part of, as a referencing column, ordered by foreign key
   * name. A column can be part of more than one foreign key.
   *
   * @param column Column
   * @return Foreign keys, which are empty if the column is not part of a foreign key, or if it or
   *     its table is only partially loaded
   */
  public static List<ForeignKey> getImportedForeignKeys(final Column column) {
    final List<ForeignKey> foreignKeys = new ArrayList<>();
    if (isPartial(column) || isPartial(column.getParent())) {
      return foreignKeys;
    }
    for (final ForeignKey foreignKey : column.getParent().getImportedForeignKeys()) {
      for (final ColumnReference columnReference : foreignKey) {
        if (column.equals(columnReference.getForeignKeyColumn())) {
          foreignKeys.add(foreignKey);
          break;
        }
      }
    }
    foreignKeys.sort(
        Comparator.comparing(
            ForeignKey::getName, Comparator.nullsFirst(Comparator.naturalOrder())));
    return foreignKeys;
  }

  public static SimpleDependantObjectType getSimpleDependantObjectType(
      final DependantObject<?> dependantObject) {
    if (dependantObject instanceof KeyColumn) {
      return SimpleDependantObjectType.key_column;
    }
    if (dependantObject instanceof BaseColumn<?>) {
      return SimpleDependantObjectType.column;
    }
    if (dependantObject instanceof Index) {
      return SimpleDependantObjectType.index;
    }
    if (dependantObject instanceof TableReference) {
      return SimpleDependantObjectType.table_reference;
    }
    if (dependantObject instanceof TableConstraint) {
      return SimpleDependantObjectType.table_constraint;
    }
    if (dependantObject instanceof Privilege<?>) {
      return SimpleDependantObjectType.privilege;
    }
    if (dependantObject instanceof Trigger) {
      return SimpleDependantObjectType.trigger;
    }
    return SimpleDependantObjectType.unknown;
  }

  /**
   * Returns the type of database object. Does not support dependant database objects like columns.
   *
   * @param databaseObject Database object
   * @return Simple database object type
   */
  public static SimpleDatabaseObjectType getSimpleTypeName(final DatabaseObject databaseObject) {
    if (databaseObject instanceof Synonym) {
      return SimpleDatabaseObjectType.synonym;
    }
    if (databaseObject instanceof Sequence) {
      return SimpleDatabaseObjectType.sequence;
    }
    if (databaseObject instanceof Function) {
      return SimpleDatabaseObjectType.function;
    }
    if (databaseObject instanceof Procedure) {
      return SimpleDatabaseObjectType.procedure;
    }
    if (databaseObject instanceof final Table table) {
      if (table.getTableType().isView()) {
        return SimpleDatabaseObjectType.view;
      }
      return SimpleDatabaseObjectType.table;
    }
    // Handle null, DependantObject, and unknown subclasses
    return SimpleDatabaseObjectType.unknown;
  }

  public static String getTypeName(final NamedObject namedObject) {
    if (namedObject instanceof final TypedObject<?> typedObject) {
      return typedObject.getType().toString();
    }
    if (namedObject instanceof Schema) {
      return "schema";
    }
    if (!(namedObject instanceof final DatabaseObject databaseObject)) {
      return "";
    }
    final SimpleDatabaseObjectType simpleTypeName = getSimpleTypeName(databaseObject);
    if (simpleTypeName == SimpleDatabaseObjectType.unknown) {
      return "";
    }
    return simpleTypeName.name();
  }

  /**
   * Checks if the name of a database object is system generated by matching it against known
   * patterns. This covers names that the database makes up for constraints and indexes, and names
   * that the database engine adds or reserves for its own use, such as {@code rowguid}, {@code
   * ROWID} and {@code ctid}.
   *
   * @param dbObject the database object to check
   * @return true if the name matches any of the patterns, false otherwise
   */
  public static boolean hasSystemGeneratedName(final DatabaseObject dbObject) {
    if (dbObject == null || isBlank(dbObject.getName())) {
      return false;
    }
    final String dbObjectName = dbObject.getName();
    if (isBlank(dbObject.getName())) {
      return false;
    }
    return SYSTEM_GENERATED_NAME_PATTERNS.test(dbObjectName);
  }

  public static String inclusionRuleString(final InclusionRule inclusionRule) {
    String inclusionRuleString = ".*";
    if (inclusionRule instanceof final InclusionRuleWithRegularExpression expression) {
      final String schemaInclusionPattern = expression.getInclusionPattern().pattern();
      if (!isBlank(schemaInclusionPattern)) {
        inclusionRuleString = schemaInclusionPattern;
      }
    }
    return inclusionRuleString;
  }

  public static boolean isPartial(final DatabaseObject databaseObject) {
    return databaseObject == null || databaseObject instanceof PartialDatabaseObject;
  }

  public static String joinColumns(
      final List<? extends Column> columns,
      final boolean omitLargeObjectColumns,
      final Identifiers identifiers) {

    requireNonNull(columns, "No columns provided");
    requireNonNull(identifiers, "No identifiers provided");

    final List<String> columnsList = new ArrayList<>();
    for (int i = 0; i < columns.size(); i++) {
      final Column column = columns.get(i);
      if (!column.isColumnDataTypeKnown()) {
        continue;
      }
      final JavaSqlTypeGroup javaSqlTypeGroup =
          column.getColumnDataType().getJavaSqlType().getJavaSqlTypeGroup();
      if (!omitLargeObjectColumns
          || javaSqlTypeGroup != JavaSqlTypeGroup.large_object
              && javaSqlTypeGroup != JavaSqlTypeGroup.object) {
        columnsList.add(identifiers.quoteName(column.getName()));
      }
    }
    return String.join(", ", columnsList);
  }

  private MetaDataUtility() {
    // Prevent instantiation
  }
}

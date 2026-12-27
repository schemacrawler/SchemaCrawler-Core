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
import schemacrawler.schema.ConceptualObjectType;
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
import us.fatehi.utility.UtilityMarker;
import us.fatehi.utility.database.IgnoreSystemGeneratedNames;

@UtilityMarker
public final class MetaDataUtility {

  private static final Predicate<String> SYSTEM_GENERATED_NAMES = new IgnoreSystemGeneratedNames();

  /**
   * @deprecated Use {@link ConceptualObjectType}, or {@link #getSimpleTypeLabel} for the type text.
   */
  @Deprecated(since = "18.1.1", forRemoval = true)
  public enum SimpleDatabaseObjectType {
    @Deprecated(since = "18.1.1", forRemoval = true)
    unknown,
    @Deprecated(since = "18.1.1", forRemoval = true)
    table,
    @Deprecated(since = "18.1.1", forRemoval = true)
    view,
    @Deprecated(since = "18.1.1", forRemoval = true)
    procedure,
    @Deprecated(since = "18.1.1", forRemoval = true)
    function,
    @Deprecated(since = "18.1.1", forRemoval = true)
    synonym,
    @Deprecated(since = "18.1.1", forRemoval = true)
    sequence;
  }

  /**
   * @deprecated Use {@link ConceptualObjectType#of}.
   */
  @Deprecated(since = "18.1.1", forRemoval = true)
  public enum SimpleDependantObjectType {
    @Deprecated(since = "18.1.1", forRemoval = true)
    key_column,
    @Deprecated(since = "18.1.1", forRemoval = true)
    column,
    @Deprecated(since = "18.1.1", forRemoval = true)
    index,
    @Deprecated(since = "18.1.1", forRemoval = true)
    table_reference,
    @Deprecated(since = "18.1.1", forRemoval = true)
    table_constraint,
    @Deprecated(since = "18.1.1", forRemoval = true)
    trigger,
    @Deprecated(since = "18.1.1", forRemoval = true)
    unknown;
  }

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

  /**
   * Returns the type of a dependant object.
   *
   * @param dependantObject Dependant object
   * @return Simple dependant object type
   * @deprecated Use {@link ConceptualObjectType#of}.
   */
  @Deprecated(since = "18.1.1", forRemoval = true)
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
    if (dependantObject instanceof Trigger) {
      return SimpleDependantObjectType.trigger;
    }
    return SimpleDependantObjectType.unknown;
  }

  /**
   * Gets the broad category of a database object, from a fixed set of values that code can rely on.
   * For example, a materialized view is a {@code view}, and a global temporary table is a {@code
   * table}. Use {@link #getTypeName} for the detailed type.
   *
   * @param databaseObject Database object
   * @return One of {@code table}, {@code view}, {@code procedure}, {@code function}, {@code
   *     sequence} or {@code synonym}, or {@code unknown} for any other object or no object
   */
  public static String getSimpleTypeLabel(final DatabaseObject databaseObject) {
    final ConceptualObjectType type = ConceptualObjectType.of(databaseObject).orElse(null);
    if (type == null) {
      return "unknown";
    }
    return switch (type) {
      case table, view, procedure, function, sequence, synonym -> type.name();
      default -> "unknown";
    };
  }

  /**
   * Returns the type of database object. Does not support dependant database objects like columns.
   *
   * @param databaseObject Database object
   * @return Simple database object type
   * @deprecated Use {@link #getSimpleTypeLabel} or {@link ConceptualObjectType#of}.
   */
  @Deprecated(since = "18.1.1", forRemoval = true)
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

  /**
   * Gets the detailed type of a named object, for people to read. For example, {@code materialized
   * view}, {@code global temporary}, {@code primary_key} or {@code schema}. For a column, this is
   * the name of its data type. Use {@link #getSimpleTypeLabel} for a fixed set of values.
   *
   * @param namedObject Named object
   * @return Type name, or an empty string when the object has no known type
   */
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
    final String typeLabel = getSimpleTypeLabel(databaseObject);
    if ("unknown".equals(typeLabel)) {
      return "";
    }
    return typeLabel;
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
    if (dbObject == null) {
      return false;
    }
    return isSystemGeneratedName(dbObject.getName());
  }

  /**
   * Checks whether a name is system generated by matching it against known patterns.
   *
   * @param name Name to check
   * @return true if the name is system generated, false otherwise
   */
  public static boolean isSystemGeneratedName(final String name) {
    return SYSTEM_GENERATED_NAMES.test(name);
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

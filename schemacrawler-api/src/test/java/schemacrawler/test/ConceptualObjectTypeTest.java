/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.KeyColumn;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Routine;
import schemacrawler.schema.RoutineType;
import schemacrawler.schema.Sequence;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;

public class ConceptualObjectTypeTest {

  private static Optional<ConceptualObjectType> constraint(final TableConstraintType type) {
    final TableConstraint constraint = mock(TableConstraint.class);
    when(constraint.getType()).thenReturn(type);
    return ConceptualObjectType.of(constraint);
  }

  private static Optional<ConceptualObjectType> routine(final RoutineType routineType) {
    final Routine routine = mock(Routine.class);
    when(routine.getRoutineType()).thenReturn(routineType);
    return ConceptualObjectType.of(routine);
  }

  private static Optional<ConceptualObjectType> table(final String tableType) {
    final Table table = mock(Table.class);
    when(table.getTableType()).thenReturn(new TableType(tableType));
    return ConceptualObjectType.of(table);
  }

  @Test
  public void constraints() {
    assertThat(
        constraint(TableConstraintType.primary_key),
        is(Optional.of(ConceptualObjectType.primary_key)));
    assertThat(
        constraint(TableConstraintType.unique), is(Optional.of(ConceptualObjectType.unique_key)));
    assertThat(
        constraint(TableConstraintType.alternate_key),
        is(Optional.of(ConceptualObjectType.unique_key)));
    assertThat(
        constraint(TableConstraintType.check),
        is(Optional.of(ConceptualObjectType.check_constraint)));
    assertThat(
        constraint(TableConstraintType.unknown),
        is(Optional.of(ConceptualObjectType.table_constraint)));
    assertThat(constraint(null), is(Optional.of(ConceptualObjectType.table_constraint)));
    final PrimaryKey primaryKey = mock(PrimaryKey.class);
    when(primaryKey.getType()).thenReturn(TableConstraintType.primary_key);
    assertThat(
        ConceptualObjectType.of(primaryKey), is(Optional.of(ConceptualObjectType.primary_key)));
  }

  @Test
  public void definitionsAndStructure() {
    final Map<ConceptualObjectType, ConceptualObjectType> broader =
        Map.of(
            ConceptualObjectType.view,
            ConceptualObjectType.table,
            ConceptualObjectType.key_column,
            ConceptualObjectType.column,
            ConceptualObjectType.primary_key,
            ConceptualObjectType.table_constraint,
            ConceptualObjectType.unique_key,
            ConceptualObjectType.table_constraint,
            ConceptualObjectType.check_constraint,
            ConceptualObjectType.table_constraint,
            ConceptualObjectType.foreign_key,
            ConceptualObjectType.table_constraint,
            ConceptualObjectType.procedure,
            ConceptualObjectType.routine,
            ConceptualObjectType.function,
            ConceptualObjectType.routine);
    final Map<ConceptualObjectType, List<ConceptualObjectType>> related =
        Map.of(
            ConceptualObjectType.catalog,
            List.of(ConceptualObjectType.schema),
            ConceptualObjectType.schema,
            List.of(ConceptualObjectType.table),
            ConceptualObjectType.table,
            List.of(
                ConceptualObjectType.column,
                ConceptualObjectType.index,
                ConceptualObjectType.trigger),
            ConceptualObjectType.key_column,
            List.of(
                ConceptualObjectType.primary_key,
                ConceptualObjectType.unique_key,
                ConceptualObjectType.foreign_key));
    for (final ConceptualObjectType type : ConceptualObjectType.values()) {
      assertThat(type.name(), type.definition().isBlank(), is(false));
      assertThat(type.name(), type.broader(), is(Optional.ofNullable(broader.get(type))));
      assertThat(type.name(), type.related(), is(related.getOrDefault(type, List.of())));
    }
  }

  @Test
  public void eighteenObjectTypes() {
    assertThat(ConceptualObjectType.values().length, is(18));
  }

  @Test
  public void keyColumns() {
    assertThat(
        ConceptualObjectType.of(mock(IndexColumn.class)),
        is(Optional.of(ConceptualObjectType.key_column)));
    assertThat(
        ConceptualObjectType.of(mock(TableConstraintColumn.class)),
        is(Optional.of(ConceptualObjectType.key_column)));
    assertThat(
        ConceptualObjectType.of(mock(KeyColumn.class)),
        is(Optional.of(ConceptualObjectType.key_column)));
  }

  @Test
  public void labelsMatchTheDesign() {
    assertThat(
        Arrays.stream(ConceptualObjectType.values()).map(Enum::name).toList(),
        is(
            List.of(
                "catalog",
                "schema",
                "table",
                "view",
                "column",
                "key_column",
                "index",
                "table_constraint",
                "primary_key",
                "unique_key",
                "check_constraint",
                "foreign_key",
                "trigger",
                "routine",
                "procedure",
                "function",
                "sequence",
                "synonym")));
    final Map<ConceptualObjectType, String> preferred =
        Map.of(
            ConceptualObjectType.primary_key,
            "primary key constraint",
            ConceptualObjectType.unique_key,
            "unique constraint",
            ConceptualObjectType.check_constraint,
            "check constraint",
            ConceptualObjectType.foreign_key,
            "referential constraint",
            ConceptualObjectType.routine,
            "SQL-invoked routine",
            ConceptualObjectType.procedure,
            "SQL-invoked stored procedure",
            ConceptualObjectType.function,
            "SQL-invoked function",
            ConceptualObjectType.sequence,
            "sequence generator");
    final Map<ConceptualObjectType, List<String>> alternate =
        Map.of(
            ConceptualObjectType.view,
            List.of("viewed table"),
            ConceptualObjectType.unique_key,
            List.of("unique key"),
            ConceptualObjectType.foreign_key,
            List.of("foreign key constraint"),
            ConceptualObjectType.routine,
            List.of("routine"),
            ConceptualObjectType.procedure,
            List.of("procedure"),
            ConceptualObjectType.function,
            List.of("function"),
            ConceptualObjectType.sequence,
            List.of("sequence"));
    for (final ConceptualObjectType type : ConceptualObjectType.values()) {
      assertThat(type.name(), type.toString(), is(type.name()));
      assertThat(type.name(), type.preferredLabel().isBlank(), is(false));
      assertThat(
          type.name(),
          type.preferredLabel(),
          is(preferred.getOrDefault(type, type.name().replace('_', ' '))));
      assertThat(type.name(), type.alternateLabels(), is(alternate.getOrDefault(type, List.of())));
      assertThat(type.name(), type.preferredLabel().contains("_"), is(false));
      for (final String label : type.alternateLabels()) {
        assertThat(type.name(), label.contains("_"), is(false));
      }
    }
  }

  @Test
  public void namedObjects() {
    assertThat(
        ConceptualObjectType.of(mock(Column.class)), is(Optional.of(ConceptualObjectType.column)));
    assertThat(
        ConceptualObjectType.of(mock(Index.class)), is(Optional.of(ConceptualObjectType.index)));
    assertThat(
        ConceptualObjectType.of(mock(Trigger.class)),
        is(Optional.of(ConceptualObjectType.trigger)));
  }

  @Test
  public void references() {
    assertThat(
        ConceptualObjectType.of(mock(ForeignKey.class)),
        is(Optional.of(ConceptualObjectType.foreign_key)));
    // An inferred reference is a constraint of unknown type
    assertThat(
        ConceptualObjectType.of(mock(TableReference.class)),
        is(Optional.of(ConceptualObjectType.table_constraint)));
  }

  @Test
  public void routinesSequencesAndSynonyms() {
    assertThat(routine(RoutineType.procedure), is(Optional.of(ConceptualObjectType.procedure)));
    assertThat(routine(RoutineType.function), is(Optional.of(ConceptualObjectType.function)));
    assertThat(routine(RoutineType.unknown), is(Optional.of(ConceptualObjectType.routine)));
    assertThat(routine(null), is(Optional.of(ConceptualObjectType.routine)));
    assertThat(
        ConceptualObjectType.of(mock(Sequence.class)),
        is(Optional.of(ConceptualObjectType.sequence)));
    assertThat(
        ConceptualObjectType.of(mock(Synonym.class)),
        is(Optional.of(ConceptualObjectType.synonym)));
  }

  @Test
  public void tablesAndViews() {
    assertThat(table("table"), is(Optional.of(ConceptualObjectType.table)));
    assertThat(table("view"), is(Optional.of(ConceptualObjectType.view)));
  }

  @Test
  public void unknownObject() {
    assertThat(ConceptualObjectType.of(null), is(Optional.empty()));
  }
}

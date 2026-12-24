/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static com.github.npathai.hamcrestopt.OptionalMatchers.isEmpty;
import static com.github.npathai.hamcrestopt.OptionalMatchers.isPresent;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.lang3.SerializationUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.namedobject.BuildableDatabaseObjectIndex;
import schemacrawler.namedobject.BuildableDependantObjectIndex;
import schemacrawler.namedobject.BuildableNamedObjectIndex;
import schemacrawler.namedobject.DatabaseObjectIndex;
import schemacrawler.namedobject.NamedObjectIndex;
import schemacrawler.namedobject.NamedObjectIndexes;
import schemacrawler.schema.Column;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightTable;

public class NamedObjectIndexesTest {

  @Test
  public void concurrentNamedAndSchemaFactoriesCreateIndependentMutableIndexes() {
    final Schema first = new SchemaReference(null, "APP");
    final Schema replacement = new SchemaReference(null, "APP");
    final Schema distinct = new SchemaReference("", "APP");
    final Schema blank = new SchemaReference();
    final BuildableNamedObjectIndex<Schema> schemas = NamedObjectIndexes.newBuildableSchemaIndex();
    final BuildableNamedObjectIndex<Schema> namedObjects =
        NamedObjectIndexes.newBuildableNamedObjectIndex();
    for (final BuildableNamedObjectIndex<Schema> index : List.of(schemas, namedObjects)) {
      assertThat(index.isEmpty(), is(true));
      index.add(first);
      index.add(replacement);
      index.add(distinct);
      index.add(blank);
      assertThat(index.size(), is(3));
      assertThat(index.lookup(first.key()).orElseThrow(), sameInstance(replacement));
      assertThat(index.lookup(distinct.key()).orElseThrow(), sameInstance(distinct));
      assertThat(index.lookup("").orElseThrow(), sameInstance(blank));
      assertThat(index.remove(first).orElseThrow(), sameInstance(replacement));
    }
    schemas.remove(blank);
    assertThat(namedObjects.lookup(""), isPresent());
    assertThat(NamedObjectIndexes.newBuildableSchemaIndex().isEmpty(), is(true));
  }

  @Test
  public void immutableNamedAndSchemaFactoriesCopyMembershipAndKeepLastDuplicate() {
    final Schema first = new SchemaReference(null, "APP");
    final Schema replacement = new SchemaReference(null, "APP");
    final Schema distinct = new SchemaReference("", "APP");
    final Schema blank = new SchemaReference();
    final List<Schema> source = new ArrayList<>(List.of(first, replacement, distinct, blank));
    final NamedObjectIndex<Schema> schemas = NamedObjectIndexes.newImmutableSchemaIndex(source);
    final NamedObjectIndex<Schema> namedObjects =
        NamedObjectIndexes.newImmutableNamedObjectIndex(source);
    source.clear();
    for (final NamedObjectIndex<Schema> index : List.of(schemas, namedObjects)) {
      assertThat(index.size(), is(3));
      assertThat(index.lookup(first.key()).orElseThrow(), sameInstance(replacement));
      assertThat(index.lookup(distinct.key()).orElseThrow(), sameInstance(distinct));
      assertThat(index.lookup("").orElseThrow(), sameInstance(blank));
      assertThrows(UnsupportedOperationException.class, () -> index.snapshot().clear());
    }
    assertThat(NamedObjectIndexes.newImmutableNamedObjectIndex(null).isEmpty(), is(true));
    assertThat(NamedObjectIndexes.newImmutableSchemaIndex(null).isEmpty(), is(true));
  }

  @Test
  public void databaseFactoriesRetainExactLookupAndDuplicatePolicies() {
    final Schema schema = new SchemaReference("CATALOG", "PUBLIC");
    final Table first = new LightTable(schema, "TABLE");
    final Table replacement = new LightTable(schema, "TABLE");
    final BuildableDatabaseObjectIndex<Table> mutable =
        NamedObjectIndexes.newBuildableDatabaseObjectIndex();
    mutable.add(first);
    mutable.add(replacement);
    assertThat(mutable.lookup(schema, "TABLE").orElseThrow(), sameInstance(replacement));

    final List<Table> source = new ArrayList<>(List.of(first, replacement));
    final DatabaseObjectIndex<Table> immutable =
        NamedObjectIndexes.newImmutableDatabaseObjectIndex(source);
    source.clear();
    assertThat(immutable.lookup(schema, "TABLE").orElseThrow(), sameInstance(first));
    assertThat(immutable.size(), is(1));
    assertThrows(UnsupportedOperationException.class, () -> immutable.snapshot().clear());

    final Routine routine = new LightProcedure(schema, "run", "specific");
    final DatabaseObjectIndex<Routine> ordinary =
        NamedObjectIndexes.newImmutableDatabaseObjectIndex(List.of(routine));
    assertThat(ordinary.lookup(schema, "run"), isEmpty());
    assertThat(ordinary.lookup(routine.key()).orElseThrow(), sameInstance(routine));
  }

  @Test
  public void dependentFactoryRetainsParentLookupAndMutation() {
    final LightTable table = new LightTable("TABLE");
    final Column column = table.addColumn("COLUMN");
    final BuildableDependantObjectIndex<Column, Table> index =
        NamedObjectIndexes.newBuildableDependantObjectIndex();
    assertThat(index.add(column), is(true));
    assertThat(index.lookup(table, "COLUMN").orElseThrow(), sameInstance(column));
    assertThat(index.remove(column).orElseThrow(), sameInstance(column));
    assertThat(index.isEmpty(), is(true));
  }

  @Test
  public void immutableFactoriesPreserveNullValidation() {
    assertThrows(
        NullPointerException.class, () -> NamedObjectIndexes.newImmutableDatabaseObjectIndex(null));
    assertThrows(
        NullPointerException.class, () -> NamedObjectIndexes.newImmutableRoutineIndex(null));
    assertThrows(
        NullPointerException.class,
        () -> NamedObjectIndexes.newImmutableNamedObjectIndex(Arrays.asList((Schema) null)));
    assertThrows(
        NullPointerException.class,
        () -> NamedObjectIndexes.newImmutableSchemaIndex(Arrays.asList((Schema) null)));
    assertThrows(
        NullPointerException.class,
        () -> NamedObjectIndexes.newImmutableDatabaseObjectIndex(Arrays.asList((Table) null)));
    assertThrows(
        NullPointerException.class,
        () -> NamedObjectIndexes.newImmutableRoutineIndex(Arrays.asList((Routine) null)));
  }

  @ParameterizedTest(name = "immutable={0}")
  @ValueSource(booleans = {true, false})
  public void routineFactoriesEnableOverloadsAndRetainPolicyAfterSerialization(
      final boolean immutable) {
    final Schema schema = new SchemaReference("CATALOG", "PUBLIC");
    final Routine first = new LightProcedure(schema, "run", "a");
    final Routine second = new LightProcedure(schema, "run", "z");
    final DatabaseObjectIndex<Routine> index;
    if (immutable) {
      index = NamedObjectIndexes.newImmutableRoutineIndex(List.of(second, first));
    } else {
      final BuildableDatabaseObjectIndex<Routine> mutable =
          NamedObjectIndexes.newBuildableRoutineIndex();
      mutable.add(second);
      mutable.add(first);
      index = mutable;
    }
    assertThat(index.getObjects(schema, "run"), is(List.of(first, second)));
    assertThat(index.lookup(schema, "run").orElseThrow(), sameInstance(first));
    assertThat(index.lookup(second.key()).orElseThrow(), sameInstance(second));
    assertThat(index.hasObjects(schema), is(true));
    assertThat(index.hasObjects(null), is(false));
    assertThrows(
        UnsupportedOperationException.class, () -> index.getObjects(schema, "run").clear());
    final DatabaseObjectIndex<Routine> copy = SerializationUtils.clone(index);
    assertThat(copy.lookup(schema, "run").orElseThrow().key(), is(first.key()));
    assertThat(copy.getObjects(schema, "run").size(), is(2));
  }
}

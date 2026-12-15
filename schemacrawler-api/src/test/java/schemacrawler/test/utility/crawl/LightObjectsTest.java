/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.ConditionTimingType;
import schemacrawler.schema.EventManipulationType;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.ForeignKeyDeferrability;
import schemacrawler.schema.ForeignKeyUpdateRule;
import schemacrawler.schema.Function;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexType;
import schemacrawler.schema.PartialDatabaseObject;
import schemacrawler.schema.RoutineType;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.schemacrawler.exceptions.NotLoadedException;
import schemacrawler.utility.MetaDataUtility;

/** Tests the light objects that are used in place of mocks. */
public class LightObjectsTest {

  private final LightTable table =
      new LightTable(new SchemaReference("catalog", "schema"), "customer");

  @Test
  public void columnFlagsKeepTheirDefaultsAndCanBeSet() {
    final LightColumn column = table.addColumn("customer_id");

    assertThat(column.isPartOfPrimaryKey(), is(true));
    assertThat(column.isPartOfUniqueIndex(), is(true));
    assertThat(column.isPartOfForeignKey(), is(false));

    column.setPartOfPrimaryKey(false);
    column.setPartOfUniqueIndex(false);
    column.setPartOfForeignKey(true);

    assertThat(column.isPartOfPrimaryKey(), is(false));
    assertThat(column.isPartOfUniqueIndex(), is(false));
    assertThat(column.isPartOfForeignKey(), is(true));
  }

  @Test
  public void columnsSortByKey() {
    final Column first = table.addColumn("alpha_id");
    final Column second = table.addColumn("beta_id");

    assertThat(first.compareTo(second), is(lessThan(0)));
    assertThat(second.compareTo(first), is(greaterThan(0)));
    assertThat(first.compareTo(first), is(0));
  }

  @Test
  public void columnValuesDefaultToEmptyAndCanBeSet() {
    final LightColumn column = table.addColumn("price");

    assertThat(column.isNullable(), is(false));
    assertThat(column.isAutoIncremented(), is(false));
    assertThat(column.getSize(), is(0));
    assertThat(column.getDecimalDigits(), is(0));
    assertThat(column.getOrdinalPosition(), is(0));
    assertThat(column.getDefaultValue(), is(nullValue()));

    column.setNullable(true);
    column.setAutoIncremented(true);
    column.setSize(10);
    column.setDecimalDigits(2);
    column.setOrdinalPosition(3);
    column.setDefaultValue("0");

    assertThat(column.isNullable(), is(true));
    assertThat(column.isAutoIncremented(), is(true));
    assertThat(column.getSize(), is(10));
    assertThat(column.getDecimalDigits(), is(2));
    assertThat(column.getOrdinalPosition(), is(3));
    assertThat(column.getDefaultValue(), is("0"));
  }

  @Test
  public void foreignKeyHoldsOrderedColumnPairsAndRules() {
    final LightTable other = new LightTable(new SchemaReference("catalog", "schema"), "orders");
    final LightColumn customerId = table.addColumn("customer_id");
    final LightColumn region = table.addColumn("region");
    final LightColumn orderCustomer = other.addColumn("customer_id");
    final LightColumn orderRegion = other.addColumn("region");

    final LightForeignKey foreignKey = new LightForeignKey("fk_customer", table, other);
    foreignKey
        .addColumnReference(customerId, orderCustomer)
        .addColumnReference(region, orderRegion)
        .withTableQualifiedName();
    foreignKey.setDeleteRule(ForeignKeyUpdateRule.cascade);
    foreignKey.setUpdateRule(ForeignKeyUpdateRule.restrict);
    foreignKey.setDeferrability(ForeignKeyDeferrability.initiallyDeferred);

    assertThat(foreignKey.getColumnReferences().size(), is(2));
    assertThat(foreignKey.getColumnReferences().get(0).getKeySequence(), is(1));
    assertThat(foreignKey.getColumnReferences().get(1).getKeySequence(), is(2));
    assertThat(foreignKey.getColumnReferences().get(1).getPrimaryKeyColumn(), is(orderRegion));
    assertThat(foreignKey.getDeleteRule(), is(ForeignKeyUpdateRule.cascade));
    assertThat(foreignKey.getUpdateRule(), is(ForeignKeyUpdateRule.restrict));
    assertThat(foreignKey.isDeferrable(), is(true));
    assertThat(foreignKey.isInitiallyDeferred(), is(true));
    assertThat(foreignKey.getSchema(), is(table.getSchema()));
    assertThat(foreignKey.getFullName(), is(table.getFullName() + ".fk_customer"));
  }

  @Test
  public void foreignKeyIsNotOptionalUnlessSet() {
    final LightTable other = new LightTable(new SchemaReference("catalog", "schema"), "orders");
    final LightForeignKey foreignKey = new LightForeignKey("fk_orders", other, table);

    assertThat(foreignKey.isOptional(), is(false));

    foreignKey.setOptional(true);

    assertThat(foreignKey.isOptional(), is(true));
  }

  @Test
  public void functionHasNameKeyAndSpecificName() {
    final Function function = new LightFunction(new SchemaReference("catalog", "schema"), "calc");

    assertThat(function.getName(), is("calc"));
    assertThat(function.getSpecificName(), is("calc_specific"));
    assertThat(function.getType(), is(RoutineType.function));
  }

  @Test
  public void indexesSortByKey() {
    final Index first = new LightIndex(table, "idx_alpha");
    final Index second = new LightIndex(table, "idx_beta");

    assertThat(first.compareTo(second), is(lessThan(0)));
    assertThat(second.compareTo(first), is(greaterThan(0)));
  }

  @Test
  public void indexHasNameKeyAndTable() {
    final Index index = new LightIndex(table, "idx_customer");

    assertThat(index.getName(), is("idx_customer"));
    assertThat(index.getParent(), is(table));
    assertThat(index.key(), is(table.key().with("idx_customer")));
    assertThat(index.getSchema(), is(table.getSchema()));
    assertThat(index.getColumns().isEmpty(), is(true));
    assertThat(index.iterator().hasNext(), is(false));
  }

  @Test
  public void indexHoldsOrderedColumnsAndFlags() {
    final LightColumn customerId = table.addColumn("customer_id");
    final LightColumn region = table.addColumn("region");

    final LightIndex index = new LightIndex(table, "idx_customer");
    index.addColumn(customerId).addColumn(region);
    index.setUnique(true);
    index.setIndexType(IndexType.hashed);
    index.withTableQualifiedName();
    table.addIndex(index);

    assertThat(index.isUnique(), is(true));
    assertThat(index.getIndexType(), is(IndexType.hashed));
    assertThat(index.getColumns().size(), is(2));
    assertThat(index.getColumns().get(0).getIndexOrdinalPosition(), is(1));
    assertThat(index.getColumns().get(1).getName(), is("region"));
    assertThat(index.getColumns().get(1).getIndex(), is(index));
    assertThat(index.lookupColumn("region").isPresent(), is(true));
    assertThat(index.getFullName(), is(table.getFullName() + ".idx_customer"));
    assertThat(table.hasIndexes(), is(true));
    assertThat(table.getIndexes(), contains(index));
  }

  @Test
  public void namedPrimaryKeyAndTableConstraintAreQualifiedByTheirTable() {
    final LightColumn customerId = table.addColumn("customer_id");
    final LightColumn region = table.addColumn("region");

    final LightPrimaryKey primaryKey = new LightPrimaryKey("pk_customer", customerId, region);
    primaryKey.withTableQualifiedName();
    final LightTableConstraint check =
        new LightTableConstraint(
            table, "ck_region", TableConstraintType.check, "region <> ''", region);

    assertThat(primaryKey.getName(), is("pk_customer"));
    assertThat(primaryKey.getFullName(), is(table.getFullName() + ".pk_customer"));
    assertThat(primaryKey.getConstrainedColumns().size(), is(2));
    assertThat(
        primaryKey.getConstrainedColumns().get(1).getTableConstraintOrdinalPosition(), is(2));
    assertThat(check.getFullName(), is(table.getFullName() + ".ck_region"));
    assertThat(check.getType(), is(TableConstraintType.check));
    assertThat(check.hasDefinition(), is(true));
    assertThat(check.getDefinition(), is("region <> ''"));
    assertThat(check.getConstrainedColumns().size(), is(1));
    assertThat(check.getParent(), is(table));
    assertThat(new LightPrimaryKey(customerId).getName(), is("PRIMARY_KEY"));
  }

  @Test
  public void overloadedFunctionsHaveDifferentKeys() {
    final SchemaReference schema = new SchemaReference("catalog", "schema");
    final Function first = new LightFunction(schema, "calc", "calc_1");
    final Function second = new LightFunction(schema, "calc", "calc_2");

    assertThat(first.key().equals(second.key()), is(false));
    assertThat(first.compareTo(second), is(lessThan(0)));
  }

  @Test
  public void partialTableFailsForMetadataThatIsNotLoaded() {
    final LightTablePartial partial =
        new LightTablePartial(new SchemaReference("catalog", "schema"), "excluded");
    final LightColumn id = partial.addColumn("id");

    assertThat(partial instanceof PartialDatabaseObject, is(true));
    assertThat(MetaDataUtility.isPartial(partial), is(true));
    assertThat(partial.getTableType(), is(TableType.UNKNOWN));
    assertThat(id.isParentPartial(), is(true));
    assertThat(partial.lookupColumn("id").isPresent(), is(true));
    assertThrows(NotLoadedException.class, partial::getPrimaryKey);
    assertThrows(NotLoadedException.class, partial::getColumns);
    assertThrows(NotLoadedException.class, partial::getImportedForeignKeys);
    assertThrows(NotLoadedException.class, partial::getIndexes);
    assertThrows(NotLoadedException.class, partial::getTableConstraints);
    assertThrows(NotLoadedException.class, partial::getTriggers);
    assertThrows(NotLoadedException.class, partial::hasPrimaryKey);
    assertThat(table.hasPrimaryKey(), is(false));
  }

  @Test
  public void procedureParametersSortByKey() {
    final LightProcedure procedure = new LightProcedure("refresh");
    final LightProcedureParameter first = new LightProcedureParameter(procedure, "alpha");
    final LightProcedureParameter second = new LightProcedureParameter(procedure, "beta");

    assertThat(first.compareTo(second), is(lessThan(0)));
    assertThat(second.compareTo(first), is(greaterThan(0)));
  }

  @Test
  public void tableHoldsForeignKeysAndConstraints() {
    final LightTable other = new LightTable(new SchemaReference("catalog", "schema"), "orders");
    final ForeignKey foreignKey = new LightForeignKey("fk_orders", other, table);
    final ForeignKey imported = new LightForeignKey("fk_customer", table, other);

    assertThat(table.hasForeignKeys(), is(false));
    assertThat(table.getForeignKeys().isEmpty(), is(true));
    assertThat(table.getImportedForeignKeys().isEmpty(), is(true));
    assertThat(table.getTableConstraints().isEmpty(), is(true));

    table.addForeignKey(foreignKey);
    table.addImportedForeignKey(imported);
    table.addTableConstraint(foreignKey);

    assertThat(table.hasForeignKeys(), is(true));
    assertThat(table.getForeignKeys(), contains(foreignKey));
    assertThat(table.getImportedForeignKeys(), contains(imported));
    assertThat(table.getTableConstraints(), contains(foreignKey));
  }

  @Test
  public void triggerHoldsEventsAndTiming() {
    final LightTrigger trigger = new LightTrigger(table, "trg_audit");
    trigger.setEventManipulationTypes(Set.of(EventManipulationType.insert));
    trigger.setConditionTiming(ConditionTimingType.before);
    trigger.withTableQualifiedName();

    assertThat(trigger.getEventManipulationTypes(), is(Set.of(EventManipulationType.insert)));
    assertThat(trigger.getConditionTiming(), is(ConditionTimingType.before));
    assertThat(trigger.getFullName(), is(table.getFullName() + ".trg_audit"));
  }

  @Test
  public void triggersSortByKey() {
    final Trigger first = new LightTrigger(table, "alpha_trigger");
    final Trigger second = new LightTrigger(table, "beta_trigger");

    assertThat(first.compareTo(second), is(lessThan(0)));
    assertThat(second.compareTo(first), is(greaterThan(0)));
  }

  @Test
  public void unnamedKeysAndConstraintsHaveEmptyNames() {
    final LightColumn customerId = table.addColumn("customer_id");
    final LightTable other = new LightTable(new SchemaReference("catalog", "schema"), "orders");

    final LightForeignKey foreignKey = new LightForeignKey(null, table, other);
    foreignKey.withTableQualifiedName();
    final LightPrimaryKey primaryKey = new LightPrimaryKey(" ", customerId);
    primaryKey.withTableQualifiedName();
    final LightTableConstraint constraint =
        new LightTableConstraint(table, null, TableConstraintType.unique, null, customerId);

    assertThat(foreignKey.getName(), is(""));
    assertThat(foreignKey.getFullName(), is(""));
    assertThat(primaryKey.getName(), is(""));
    assertThat(primaryKey.getFullName(), is(""));
    assertThat(constraint.getName(), is(""));
    assertThat(constraint.getFullName(), is(""));
  }
}

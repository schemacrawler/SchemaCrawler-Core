/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.ermodel.associations;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightIndex;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightTable;

public class ImplicitAssociationAnalyzerGeneratedNameTest {

  @Test
  public void customerIdIsStillAssociatedAmongRowGuidColumns() {
    final LightTable customer = tableWithPrimaryKey("customer", "customer_id");
    column(customer, "rowguid", false);
    final LightTable orders = tableWithPrimaryKey("orders", "order_id");
    column(orders, "customer_id", false);
    column(orders, "rowguid", false);

    final Collection<ColumnReference> associations = analyze(customer, orders);

    assertThat(associations, hasSize(1));
    final ColumnReference association = associations.iterator().next();
    assertThat(association.getForeignKeyColumn().getName(), is("customer_id"));
    assertThat(association.getForeignKeyColumn().getParent().getName(), is("orders"));
    assertThat(association.getPrimaryKeyColumn().getName(), is("customer_id"));
    assertThat(association.getPrimaryKeyColumn().getParent().getName(), is("customer"));
  }

  @Test
  public void idSuffixInsideASegmentIsStillAssociated() {
    final LightTable customer = tableWithPrimaryKey("customer", "custid");
    final LightTable orders = tableWithPrimaryKey("orders", "order_id");
    column(orders, "custid", false);

    final Collection<ColumnReference> associations = analyze(customer, orders);

    assertThat(associations, hasSize(1));
    final ColumnReference association = associations.iterator().next();
    assertThat(association.getForeignKeyColumn().getName(), is("custid"));
    assertThat(association.getPrimaryKeyColumn().getParent().getName(), is("customer"));
  }

  @Test
  public void rowGuidColumnsAreNotAssociated() {
    final LightTable first = tableWithUniqueRowGuid("first", "rowguid");
    final LightTable second = tableWithUniqueRowGuid("second", "rowguid");
    final LightTable third = tableWithUniqueRowGuid("third", "RowGuid");

    assertThat(analyze(first, second, third), empty());
  }

  @Test
  public void rowGuidColumnIsNotAReferencingColumn() {
    final LightTable customer = tableWithPrimaryKey("customer", "customer_id");
    final LightTable orders = tableWithPrimaryKey("orders", "rowguid");
    column(orders, "customer_id", false);
    column(orders, "ROWGUID", false);

    final Collection<ColumnReference> associations = analyze(customer, orders);

    assertThat(associations, hasSize(1));
    assertThat(associations.iterator().next().getForeignKeyColumn().getName(), is("customer_id"));
  }

  private Collection<ColumnReference> analyze(final Table... tables) {
    final List<Table> tableList = List.of(tables);
    final TableMatchKeys tableMatchKeys = new TableMatchKeys(tableList);
    final ImplicitAssociationAnalyzer analyzer =
        new ImplicitAssociationAnalyzer(tableMatchKeys, new IdMatcher());
    return analyzer.analyzeTables();
  }

  private LightColumn column(final LightTable parent, final String name, final boolean isPk) {
    final LightColumn column = parent.addColumn(name);
    column.setPartOfPrimaryKey(isPk);
    column.setPartOfForeignKey(false);
    column.setPartOfUniqueIndex(false);
    return column;
  }

  private LightTable tableWithUniqueRowGuid(final String tableName, final String rowGuidName) {
    final LightTable table = tableWithPrimaryKey(tableName, "id");
    final LightColumn rowGuid = column(table, rowGuidName, false);
    final LightIndex index = new LightIndex(table, "ak_%s_rowguid".formatted(tableName));
    index.addColumn(rowGuid);
    index.setUnique(true);
    table.addIndex(index);
    return table;
  }

  private LightTable tableWithPrimaryKey(final String tableName, final String keyColumnName) {
    final LightTable table = new LightTable(tableName);
    final LightColumn keyColumn = column(table, keyColumnName, true);
    table.setPrimaryKey(new LightPrimaryKey(keyColumn));
    return table;
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;
import static schemacrawler.crawl.SortTestUtility.newTable;

import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.Grant;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import us.fatehi.utility.OptionalBoolean;

public class GrantAccessorsTest {

  private final Table table = newTable(new SchemaReference("catalog", "schema"), "table");

  @Test
  public void grantOnColumn() {
    final MutableColumn column = new MutableColumn(table, "column");
    final MutablePrivilege<Column> privilege =
        new MutablePrivilege<>(new ColumnPointer(column), "UPDATE");
    privilege.addGrant("grantor", "grantee", OptionalBoolean.true_value);

    final Grant<Column> grant = List.copyOf(privilege.getGrants()).get(0);
    assertThat(grant.getGrantedOn(), is(sameInstance((Column) column)));
    assertThat(grant.getPrivilegeType(), is("UPDATE"));
  }

  @Test
  public void grantOnTable() {
    final MutablePrivilege<Table> privilege =
        new MutablePrivilege<>(new TablePointer(table), "SELECT");
    privilege.addGrant("grantor", "grantee", OptionalBoolean.false_value);

    final Grant<Table> grant = List.copyOf(privilege.getGrants()).get(0);
    assertThat(grant.getGrantedOn(), is(sameInstance(table)));
    assertThat(grant.getPrivilegeType(), is("SELECT"));
    assertThat(privilege.getPrivilegeType(), is("SELECT"));
    assertThat(privilege.getName(), is("SELECT"));
  }

  @Test
  public void grantable() {
    final MutablePrivilege<Table> privilege =
        new MutablePrivilege<>(new TablePointer(table), "SELECT");
    privilege.addGrant("grantor", "yes", OptionalBoolean.true_value);
    privilege.addGrant("grantor", "no", OptionalBoolean.false_value);
    privilege.addGrant("grantor", "unknown", OptionalBoolean.unknown);

    for (final Grant<Table> grant : privilege.getGrants()) {
      switch (grant.getGrantee()) {
        case "yes" -> {
          assertThat(grant.getGrantable(), is(OptionalBoolean.true_value));
          assertThat(grant.isGrantable(), is(true));
        }
        case "no" -> {
          assertThat(grant.getGrantable(), is(OptionalBoolean.false_value));
          assertThat(grant.isGrantable(), is(false));
        }
        default -> {
          assertThat(grant.getGrantable(), is(OptionalBoolean.unknown));
          assertThat(grant.isGrantable(), is(false));
        }
      }
    }
  }
}

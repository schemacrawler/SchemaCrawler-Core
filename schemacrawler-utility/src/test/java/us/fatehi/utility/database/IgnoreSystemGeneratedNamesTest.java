/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class IgnoreSystemGeneratedNamesTest {

  private static final IgnoreSystemGeneratedNames SYSTEM_GENERATED_NAMES =
      new IgnoreSystemGeneratedNames();

  @ParameterizedTest
  @ValueSource(
      strings = {
        "2200_16386_1_not_null",
        "employee_businessentityid_not_null",
        "publishers_pkey",
        "orders_customer_fkey",
        "orders_ibfk_1",
        "SYS_C008753",
        "PK__Publishe__3214EC071D6AAAD3",
        "INTEG_42",
        "SQL240101120000123",
        "rowguid",
        "RowGuid",
        "msrepl_tran_version",
        "ROWID",
        "SYS_NC00012$",
        "ctid",
        "_ROWID_",
        "DB_ROW_ID"
      })
  public void generatedNames(final String name) {
    assertThat(SYSTEM_GENERATED_NAMES.test(name), is(true));
  }

  @Test
  public void nullAndBlankNames() {
    assertThat(SYSTEM_GENERATED_NAMES.test(null), is(false));
    assertThat(SYSTEM_GENERATED_NAMES.test(""), is(false));
    assertThat(SYSTEM_GENERATED_NAMES.test("   "), is(false));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "fk_order_customer",
        "customer_id",
        "modified_date",
        "not_null_reason",
        "row_guid",
        "AK_Employee_rowguid"
      })
  public void userChosenNames(final String name) {
    assertThat(SYSTEM_GENERATED_NAMES.test(name), is(false));
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.sort;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;

import org.junit.jupiter.api.Test;
import schemacrawler.schemacrawler.SchemaReference;

public class SchemaReferenceSortTest {

  @Test
  public void nullSchemasAndNullableComponentsSortFirst() {
    final SchemaReference absentCatalog = new SchemaReference(null, "schema");
    final SchemaReference absentSchema = new SchemaReference("catalog", null);
    final SchemaReference named = new SchemaReference("catalog", "schema");
    final SchemaReference empty = new SchemaReference("catalog", "");

    assertThat(named.compareTo(null), is(greaterThan(0)));

    assertThat(named.compareTo(absentCatalog), is(greaterThan(0)));
    assertThat(absentCatalog.compareTo(named), is(lessThan(0)));

    assertThat(named.compareTo(absentSchema), is(greaterThan(0)));
    assertThat(absentSchema.compareTo(named), is(lessThan(0)));

    assertThat(empty.compareTo(absentSchema), is(greaterThan(0)));

    assertThat(absentSchema.compareTo(new SchemaReference("catalog", null)), is(0));
  }
}

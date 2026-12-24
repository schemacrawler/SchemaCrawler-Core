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
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.NamedObjectKey;

public class NamedObjectKeySortTest {

  @Test
  public void nullKeysAndComponentsSortFirstWithoutCollapsingEmptyComponents() {
    final NamedObjectKey absent = new NamedObjectKey("catalog", null);
    final NamedObjectKey empty = new NamedObjectKey("catalog", "");
    final NamedObjectKey named = new NamedObjectKey("catalog", "schema");
    assertThat(named.compareTo(null), is(greaterThan(0)));
    assertThat(empty.compareTo(absent), is(greaterThan(0)));
    assertThat(absent.compareTo(empty), is(lessThan(0)));
    assertThat(named.compareTo(absent), is(greaterThan(0)));
    assertThat(named.compareTo(new NamedObjectKey(null, "schema")), is(greaterThan(0)));
    assertThat(
        new NamedObjectKey(null, "").compareTo(new NamedObjectKey(null, null)), is(greaterThan(0)));
    assertThat(absent.compareTo(new NamedObjectKey("catalog", null)), is(0));
    final List<NamedObjectKey> keys = new ArrayList<>(List.of(absent, named, empty));
    Collections.sort(keys);
    assertThat(keys, is(List.of(absent, empty, named)));
  }

  @Test
  public void testComparable() {
    final NamedObjectKey key1 = new NamedObjectKey("a", "b");
    final NamedObjectKey key2 = new NamedObjectKey("a", "c");
    final NamedObjectKey key3 = new NamedObjectKey("b", "a");
    final NamedObjectKey key4 = new NamedObjectKey("a", "b", "c");
    final NamedObjectKey key1Duplicate = new NamedObjectKey("a", "b");

    assertThat(
        "NamedObjectKey should implement Comparable", key1, is(instanceOf(Comparable.class)));

    final List<NamedObjectKey> keys = new ArrayList<>();
    keys.add(key3);
    keys.add(key2);
    keys.add(key4);
    keys.add(key1);

    Collections.sort(keys);

    assertThat(keys.get(0), is(key1));
    assertThat(keys.get(1), is(key4));
    assertThat(keys.get(2), is(key2));
    assertThat(keys.get(3), is(key3));

    assertThat("compareTo should return 0 for equal objects", key1.compareTo(key1Duplicate), is(0));
    assertThat(key1.compareTo(key2), is(lessThan(0)));
    assertThat(key2.compareTo(key1), is(greaterThan(0)));
    assertThat(key1.compareTo(key4), is(lessThan(0)));
    assertThat(key4.compareTo(key1), is(greaterThan(0)));
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests composite detection on hand-made names, with no catalog. */
public class CompositeTermDetectorTest {

  private static void addRoutines(final NamesFixture fixture, final String name, final int count) {
    for (int i = 0; i < count; i++) {
      fixture.add(ObjectKind.ROUTINE, "get" + i + "_" + name);
    }
  }

  private static Set<String> detect(final NamesFixture fixture) {
    final Names names = fixture.build();
    return new CompositeTermDetector(names).detect(names.allStems());
  }

  @Test
  public void wordsAlwaysTogether() {
    final NamesFixture fixture = new NamesFixture();
    addRoutines(fixture, "credit_card", 5);

    assertThat(detect(fixture), containsInAnyOrder("credit card"));
  }

  @Test
  public void wordsSometimesTogether() {
    final NamesFixture fixture = new NamesFixture();
    addRoutines(fixture, "purchase_order", 5);
    addRoutines(fixture, "purchase", 5);
    addRoutines(fixture, "order", 5);

    assertThat(detect(fixture), is(empty()));
  }

  @Test
  public void minimumOwnersBoundary() {
    final NamesFixture fixture = new NamesFixture();
    addRoutines(fixture, "credit_card", 4);

    assertThat(detect(fixture), is(empty()));
  }

  @Test
  public void shareBoundary() {
    final NamesFixture atShare = new NamesFixture();
    addRoutines(atShare, "credit_card", 19);
    addRoutines(atShare, "credit", 1);
    addRoutines(atShare, "card", 1);
    assertThat(detect(atShare), hasItem("credit card"));

    final NamesFixture belowShare = new NamesFixture();
    addRoutines(belowShare, "credit_card", 18);
    addRoutines(belowShare, "credit", 2);
    addRoutines(belowShare, "card", 2);
    assertThat(detect(belowShare), is(empty()));
  }

  @Test
  public void wordsWithASegmentGap() {
    final NamesFixture fixture = new NamesFixture();
    addRoutines(fixture, "customer_id_type", 5);
    addRoutines(fixture, "customer_id_status", 5);

    assertThat(detect(fixture), is(empty()));
  }
}

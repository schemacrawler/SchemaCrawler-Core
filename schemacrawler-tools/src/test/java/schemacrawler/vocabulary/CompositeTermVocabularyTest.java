/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;

/** Tests composite terms through the public {@link Vocabulary}. */
public class CompositeTermVocabularyTest {

  private static void addRoutines(
      final TestCatalogBuilder builder, final String name, final int count) {
    for (int i = 0; i < count; i++) {
      builder.routine("get" + i + "_" + name);
    }
  }

  private static Map<String, Integer> counts(final TestCatalogBuilder builder) {
    return VocabularyBuilder.builder(builder.build()).build().terms().stream()
        .collect(Collectors.toMap(VocabularyTerm::stem, VocabularyTerm::objectCount));
  }

  @Test
  public void namingStylesGiveOneComposite() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "BusinessEntity", 2);
    addRoutines(builder, "business_entity", 2);
    builder.routine("load_BUSINESS_ENTITY");

    assertThat(counts(builder), hasEntry("business entity", 5));
  }

  @Test
  public void singularAndPluralCompositesAreSeparate() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "order_items", 6);
    addRoutines(builder, "order_item_total", 5);

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("order items", 6));
    assertThat(counts, hasEntry("order item", 5));
  }

  @Test
  public void onlyWordsUsedElsewhereAreKept() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "business_entity", 27);
    addRoutines(builder, "business_phone", 1);

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("business entity", 27));
    assertThat(counts, hasEntry("business", 28));
    assertThat(counts, not(hasKey("entity")));
  }

  @Test
  public void wordsThatNeverOccurAloneAreDropped() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "country_region", 5);

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("country region", 5));
    assertThat(counts, not(hasKey("country")));
    assertThat(counts, not(hasKey("region")));
  }

  @Test
  public void overlappingPairsAreEachCounted() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "business_entity_type", 5);

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("business entity", 5));
    assertThat(counts, hasEntry("entity type", 5));
    assertThat(counts, not(hasKey("entity")));
    // "type" is a class word
    assertThat(counts, not(hasKey("type")));
  }

  @Test
  public void compositeWithAClassWordStays() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "phone_number", 7);
    addRoutines(builder, "order_number", 3);

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("phone number", 7));
    assertThat(counts, not(hasKey("order number")));
    assertThat(counts, not(hasKey("number")));
  }

  @Test
  public void compositeWithAGenericWordStays() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    for (int i = 0; i < 5; i++) {
      builder.table("unit" + i, "first_name");
    }
    for (int i = 5; i < 9; i++) {
      builder.table("unit" + i, "city_name");
    }
    for (int i = 9; i < 24; i++) {
      builder.table("unit" + i);
    }

    final Map<String, Integer> counts = counts(builder);

    assertThat(counts, hasEntry("first name", 5));
    // "name" is a generic column word
    assertThat(counts, not(hasKey("name")));
  }

  @Test
  public void genericCompositeIsDropped() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    for (int i = 0; i < 8; i++) {
      builder.table("unit" + i, "modified_date");
    }

    assertThat(counts(builder), not(hasKey("modified date")));
  }

  @Test
  public void tableHasItsCompositesInRankOrder() {
    final TestCatalogBuilder builder = new TestCatalogBuilder();
    addRoutines(builder, "business_entity", 6);
    addRoutines(builder, "address", 3);
    final Catalog catalog = builder.table("BusinessEntityAddress").build();
    final Table table = catalog.getTables().iterator().next();

    final List<String> terms =
        VocabularyBuilder.builder(catalog).build().termsOf(table.key()).stream()
            .map(VocabularyTerm::word)
            .toList();

    assertThat(terms, hasItems("business entity", "address"));
    assertThat(terms, not(hasItems("business")));
    assertThat(terms, not(hasItems("entity")));
    assertThat(terms.indexOf("business entity"), lessThan(terms.indexOf("address")));
  }
}

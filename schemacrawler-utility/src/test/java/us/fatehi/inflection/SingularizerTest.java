/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.inflection;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

public class SingularizerTest {

  @ParameterizedTest
  @CsvSource({
    "orders, order",
    "customers, customer",
    "categories, category",
    "addresses, address",
    "statuses, status",
    "classes, class",
    "processes, process",
    "buses, bus",
    "analyses, analysis",
    "indices, index",
    "ids, id"
  })
  @DisplayName("Regular and common plurals are singularized")
  public void singularizePlurals(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "status",
        "address",
        "class",
        "process",
        "bus",
        "access",
        "business",
        "glass",
        "bonus",
        "campus",
        "virus",
        "census",
        "canvas",
        "atlas",
        "chassis",
        "analysis",
        "basis",
        "lens",
        "gas",
        "alias",
        "bias",
        "plus",
        "surplus",
        "nexus",
        "genus",
        "locus",
        "nucleus",
        "apparatus",
        "thesaurus",
        "axis",
        "iris",
        "metropolis",
        "pancreas"
      })
  @DisplayName("Singular words that end in s are left alone")
  public void singularizeSingularWordsEndingInS(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "previous",
        "various",
        "anonymous",
        "continuous",
        "numerous",
        "obvious",
        "ambiguous",
        "nutritious"
      })
  @DisplayName("Adjectives that end in ous are left alone")
  public void singularizeAdjectivesEndingInOus(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @CsvSource({
    "aliases, alias",
    "biases, bias",
    "surpluses, surplus",
    "nexuses, nexus",
    "axes, axis",
    "buses, bus",
    "bonuses, bonus",
    "campuses, campus",
    "viruses, virus",
    "gases, gas",
    "lenses, lens",
    "pluses, plus",
    "BONUSES, bonus",
    "uses, use",
    "houses, house",
    "causes, cause",
    "bases, base",
    "databases, database"
  })
  @DisplayName("Plurals of words that end in s are singularized")
  public void singularizePluralsOfWordsEndingInS(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @ValueSource(strings = {"series", "news", "information", "equipment", "species"})
  @DisplayName("Uncountable words are left alone")
  public void singularizeUncountable(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @Test
  @DisplayName("Singularizing is case-insensitive")
  public void singularizeCaseInsensitive() {
    assertThat(Singularizer.singularize("ORDERS"), is("order"));
    assertThat(Singularizer.singularize("Status"), is("status"));
    assertThat(Singularizer.singularize("ADDRESS"), is("address"));
  }

  @Test
  @DisplayName("Irregular plurals are singularized")
  public void singularizeIrregular() {
    assertThat(Singularizer.singularize("people"), is("person"));
    assertThat(Singularizer.singularize("children"), is("child"));
    assertThat(Singularizer.singularize("men"), is("man"));
  }

  @Test
  @DisplayName("Words that are not words, such as identifiers, are handled without error")
  public void singularizeIdentifiers() {
    assertThat(Singularizer.singularize("id"), is("id"));
    assertThat(Singularizer.singularize("address1"), is("address1"));
    assertThat(Singularizer.singularize(""), is(""));
  }

  @Test
  @DisplayName("Singularizing is stable when applied to its own output")
  public void singularizeIdempotent() {
    for (final String word :
        new String[] {
          "orders",
          "status",
          "address",
          "class",
          "process",
          "bus",
          "categories",
          "statuses",
          "people",
          "cookies",
          "valves",
          "wolves",
          "women",
          "taxis",
          "analyses",
          "caches",
          "heroes"
        }) {
      final String once = Singularizer.singularize(word);
      assertThat(word, Singularizer.singularize(once), is(once));
    }
  }

  @ParameterizedTest
  @CsvSource({
    "boxes, box",
    "batches, batch",
    "dishes, dish",
    "buzzes, buzz",
    "taxes, tax",
    "businesses, business",
    "responses, response",
    "sizes, size",
    "prices, price",
    "services, service",
    "offices, office",
    "invoices, invoice",
    "trees, tree",
    "settings, setting",
    "urls, url"
  })
  @DisplayName("Regular plurals lose the plural ending")
  public void singularizeRegularEndings(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @CsvSource({
    "movies, movie",
    "cookies, cookie",
    "ties, tie",
    "pies, pie",
    "calories, calorie",
    "queries, query",
    "entries, entry",
    "histories, history"
  })
  @DisplayName("Plurals ending in ies")
  public void singularizeIes(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @CsvSource({
    "waves, wave",
    "valves, valve",
    "curves, curve",
    "drives, drive",
    "resolves, resolve",
    "archives, archive",
    "wolves, wolf",
    "shelves, shelf",
    "leaves, leaf",
    "thieves, thief",
    "knives, knife",
    "lives, life",
    "halves, half",
    "scarves, scarf",
    "bookshelves, bookshelf"
  })
  @DisplayName("Plurals ending in ves")
  public void singularizeVes(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @CsvSource({
    "heroes, hero",
    "potatoes, potato",
    "tomatoes, tomato",
    "shoes, shoe",
    "canoes, canoe",
    "photos, photo",
    "videos, video",
    "logos, logo",
    "caches, cache",
    "headaches, headache",
    "aches, ache",
    "approaches, approach",
    "women, woman",
    "firemen, fireman",
    "salesmen, salesman"
  })
  @DisplayName("Plurals ending in oes, ches and men")
  public void singularizeOesChesMen(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @ValueSource(strings = {"specimen", "regimen", "abdomen", "omen", "stamen"})
  @DisplayName("Singular words ending in men are left alone")
  public void singularizeSingularMen(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @CsvSource({
    "people, person",
    "children, child",
    "feet, foot",
    "teeth, tooth",
    "geese, goose",
    "mice, mouse",
    "oxen, ox",
    "quizzes, quiz",
    "analyses, analysis",
    "axes, axis",
    "crises, crisis",
    "hypotheses, hypothesis",
    "indices, index",
    "matrices, matrix",
    "vertices, vertex",
    "nuclei, nucleus",
    "criteria, criterion",
    "bacteria, bacterium",
    "algae, alga",
    "schemata, schema"
  })
  @DisplayName("Irregular plurals")
  public void singularizeIrregularPlurals(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @ValueSource(strings = {"arthritis", "tennis", "this", "chassis", "metropolis", "pelvis"})
  @DisplayName("Words ending in itis, sis and other listed words ending in is are left alone")
  public void singularizeSingularEndingInIs(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @CsvSource({
    "menus, menu",
    "cpus, cpu",
    "gpus, gpu",
    "gurus, guru",
    "bayous, bayou",
    "caches, cache",
    "saves, save",
    "gives, give",
    "slice, slice",
    "metadata, metadata",
    "georgia, georgia",
    "vista, vista"
  })
  @DisplayName("Words that the earlier patterns got wrong")
  public void singularizeEarlierErrors(final String word, final String singular) {
    assertThat(Singularizer.singularize(word), is(singular));
  }

  @ParameterizedTest
  @CsvSource({"taxis, taxi", "kiwis, kiwi", "alibis, alibi"})
  @DisplayName("Plurals of words ending in i")
  public void singularizePluralsOfWordsEndingInI(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"data", "media", "metadata", "series", "species", "news", "fish", "sheep"})
  @DisplayName("Invariant words are left alone")
  public void singularizeInvariant(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @ValueSource(strings = {"quota", "delta", "meta", "beta", "formula", "agenda", "idea", "camera"})
  @DisplayName("Singular words ending in a are left alone")
  public void singularizeSingularEndingInA(final String word) {
    assertThat(Singularizer.singularize(word), is(word));
  }

  @ParameterizedTest
  @CsvSource({
    "ORDERS, order",
    "Orders, order",
    "STATUS, status",
    "Status, status",
    "BONUSES, bonus",
    "Bonuses, bonus",
    "CATEGORIES, category",
    "Categories, category",
    "People, person",
    "PEOPLE, person",
    "FIREMEN, fireman",
    "VALVES, valve",
    "WOLVES, wolf"
  })
  @DisplayName("The result is in lowercase, whatever the case of the word")
  public void singularizeReturnsLowercase(final String word, final String singular) {
    assertThat(Singularizer.singularize(word), is(singular));
  }

  @Test
  @DisplayName("Null, short, empty and non-word input is safe")
  public void singularizeSafeOnAnyInput() {
    assertThat(Singularizer.singularize(null) == null, is(true));
    assertThat(Singularizer.singularize(""), is(""));
    assertThat(Singularizer.singularize("a"), is("a"));
    assertThat(Singularizer.singularize("A"), is("a"));
    assertThat(Singularizer.singularize("us"), is("us"));
    assertThat(Singularizer.singularize("US"), is("us"));
    assertThat(Singularizer.singularize("order_id"), is("order_id"));
    assertThat(Singularizer.singularize("12345"), is("12345"));
    assertThat(Singularizer.singularize("---"), is("---"));
    // Lowercasing a dotted capital I gives two characters
    assertThat(Singularizer.singularize("İRDERS"), is("i̇rder"));
    assertThat(Singularizer.singularize("ＯＲＤＥＲＳ"), is("ｏｒｄｅｒｓ"));
  }

  @Test
  @DisplayName("Words are read as code points, so characters outside the basic plane count once")
  public void singularizeCodePoints() {
    final String emoji = new String(Character.toChars(0x1F600));
    final String capital = new String(Character.toChars(0x10400));
    final String small = new String(Character.toChars(0x10428));
    // Two code points, but three char values: too short to singularize
    assertThat(Singularizer.singularize(emoji + "s"), is(emoji + "s"));
    // Three code points
    assertThat(Singularizer.singularize(emoji + emoji + "s"), is(emoji + emoji));
    // An upper case letter outside the basic plane is lowercased
    assertThat(Singularizer.singularize(capital + "boxes"), is(small + "box"));
    assertThat(Singularizer.singularize(capital + "ORDERS"), is(small + "order"));
    // A compound with a letter outside the basic plane
    assertThat(Singularizer.singularize(capital + "orders-in-law"), is(small + "order-in-law"));
  }

  @Test
  @DisplayName("Words of a compound are separated by Unicode white space and dashes")
  public void singularizeCompoundSeparators() {
    // Space, hyphen, tab, no-break space, em space, en dash, Unicode hyphen
    final int[] separators = {0x20, 0x2D, 0x09, 0xA0, 0x2003, 0x2013, 0x2010};
    for (final int codePoint : separators) {
      final String separator = new String(Character.toChars(codePoint));
      assertThat(
          Singularizer.singularize("orders" + separator + "of" + separator + "magnitude"),
          is("order" + separator + "of" + separator + "magnitude"));
    }
    assertThat(Singularizer.singularize("orders_of_magnitude"), is("orders_of_magnitude"));
  }

  @ParameterizedTest
  @CsvSource({
    "animaux, animal",
    "journaux, journal",
    "chevaux, cheval",
    "hopitaux, hopital",
    "canaux, canal",
    "locaux, local",
    "ANIMAUX, animal",
    "noyaux, noyau",
    "tuyaux, tuyau",
    "faux, faux",
    "chaux, chaux",
    "chateaux, chateau",
    "bordeaux, bordeaux",
    "animal, animal"
  })
  @DisplayName("French plurals that end in aux are singularized, in any text")
  public void singularizeAux(final String word, final String singular) {
    assertThat(Singularizer.singularize(word), is(singular));
  }
}

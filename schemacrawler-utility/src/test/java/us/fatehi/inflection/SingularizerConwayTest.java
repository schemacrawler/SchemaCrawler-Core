/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.inflection;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import us.fatehi.utility.ioresource.ClasspathInputResource;

/**
 * Checks the singularizer against the cases in Damian Conway, <a
 * href="https://blob.perl.org/tpc/1998/User_Applications/Algorithmic%20Approach%20Plurals/Algorithmic_Plurals.html">An
 * Algorithmic Approach to English Pluralization</a>, The Perl Conference, 1998, which describes the
 * Perl module Lingua::EN::Inflect. The paper forms plurals from singular words, so each test turns
 * a plural that the paper forms back into its singular.
 *
 * <p>All the words in Appendix A that are inflected as nouns are in the data file {@code
 * conway-plurals.txt}, with both the anglicized and the classical plural of each. The steps of
 * Algorithm 1, which forms plural nouns, and the examples in the text of the paper are in the tests
 * below. The cases of the paper that are not covered, because they do not apply to the words in
 * database names, are the pronouns, verbs, adjectives and genitives of Tables A.4 to A.9 and
 * Algorithms 2 and 3, and the number-insensitive comparison of Algorithm 5.
 */
public class SingularizerConwayTest {

  @Test
  @DisplayName("Every plural of Appendix A is singularized, and its singular is not changed")
  public void appendixA() throws IOException {
    final List<String> failures = new ArrayList<>();
    int count = 0;
    try (final BufferedReader reader =
        new ClasspathInputResource("us/fatehi/inflection/conway-plurals.txt")
            .openNewInputReader(UTF_8)) {
      String line;
      while ((line = reader.readLine()) != null) {
        final String trimmed = line.strip();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
          continue;
        }
        count++;
        final int separator = trimmed.indexOf('=');
        final String plural = trimmed.substring(0, separator);
        final String singular = trimmed.substring(separator + 1);
        final String result = Singularizer.singularize(plural);
        if (!singular.equals(result)) {
          failures.add("%s -> %s, expected %s".formatted(plural, result, singular));
        }
        final String again = Singularizer.singularize(singular);
        if (!singular.equals(again)) {
          failures.add("singular %s -> %s, expected no change".formatted(singular, again));
        }
      }
    }

    assertThat(count, greaterThan(340));
    assertThat(failures.toString(), failures.isEmpty(), is(true));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Where database names differ from the paper, database names win")
  @CsvSource(
      delimiter = '|',
      value = {
        "data|data",
        "media|media",
        "agenda|agenda",
        "stamina|stamina",
        "graffiti|graffiti",
        "bases|base",
        "genii|genius",
        "opera|opera",
        "datum|datum",
        "medium|medium",
        "mediums|medium",
        "stamen|stamen"
      })
  public void differencesFromThePaper(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 4: irregular inflections for common suffixes")
  @CsvSource(
      delimiter = '|',
      value = {
        "men|man",
        "women|woman",
        "policemen|policeman",
        "chairmen|chairman",
        "mice|mouse",
        "lice|louse",
        "dormice|dormouse",
        "teeth|tooth",
        "geese|goose",
        "feet|foot",
        "protozoa|protozoon",
        "synopses|synopsis",
        "analyses|analysis",
        "axes|axis",
        "crises|crisis",
        "diagnoses|diagnosis",
        "parentheses|parenthesis",
        "testes|testis"
      })
  public void rule01(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 5: fully assimilated classical inflections")
  @CsvSource(
      delimiter = '|',
      value = {
        "codices|codex",
        "indices|index",
        "vertices|vertex",
        "bacteria|bacterium",
        "criteria|criterion",
        "phenomena|phenomenon",
        "aphelia|aphelion",
        "vertebrae|vertebra",
        "algae|alga",
        "alumnae|alumna"
      })
  public void rule02(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 6: classical variants of modern inflections")
  @CsvSource(
      delimiter = '|',
      value = {
        "aviatrices|aviatrix",
        "executrices|executrix",
        "chateaux|chateau",
        "plateaux|plateau",
        "milieux|milieu",
        "phalanges|phalanx",
        "larynges|larynx",
        "sphinges|sphinx",
        "foramina|foramen",
        "stigmata|stigma",
        "dogmata|dogma",
        "irides|iris",
        "stimuli|stimulus",
        "nuclei|nucleus",
        "genera|genus",
        "radii|radius",
        "corpora|corpus",
        "tempi|tempo",
        "soprani|soprano",
        "graffito|graffito",
        "cherubim|cherub",
        "afreeti|afreet",
        "ganglia|ganglion",
        "matrices|matrix",
        "appendices|appendix"
      })
  public void rule03(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 7: -ch, -sh and -ss take es")
  @CsvSource(
      delimiter = '|',
      value = {
        "churches|church",
        "wishes|wish",
        "classes|class",
        "dishes|dish",
        "glasses|glass",
        "buses|bus",
        "boxes|box",
        "foxes|fox",
        "quizzes|quiz"
      })
  public void rule04(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 8: -f and -fe take ves")
  @CsvSource(
      delimiter = '|',
      value = {
        "wolves|wolf",
        "elves|elf",
        "halves|half",
        "calves|calf",
        "leaves|leaf",
        "sheaves|sheaf",
        "dwarves|dwarf",
        "scarves|scarf",
        "lives|life",
        "wives|wife",
        "knives|knife"
      })
  public void rule05(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 9: -y takes ys after a vowel and ies after a consonant")
  @CsvSource(
      delimiter = '|',
      value = {
        "storeys|storey",
        "stays|stay",
        "keys|key",
        "boys|boy",
        "stories|story",
        "skies|sky",
        "ferries|ferry",
        "soliloquies|soliloquy",
        "trilbys|trilby",
        "genies|genie"
      })
  public void rule06(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName(
      "Algorithm 1, step 10: -o takes os after a vowel or in listed words, and oes otherwise")
  @CsvSource(
      delimiter = '|',
      value = {
        "lassos|lasso",
        "solos|solo",
        "photos|photo",
        "pianos|piano",
        "folios|folio",
        "bamboos|bamboo",
        "studios|studio",
        "radios|radio",
        "potatoes|potato",
        "dominoes|domino",
        "tomatoes|tomato",
        "heroes|hero",
        "echoes|echo"
      })
  public void rule07(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 11: compound words")
  @CsvSource(
      delimiter = '|',
      value = {
        "mothers-in-law|mother-in-law",
        "Postmasters General|postmaster general",
        "Major Generals|major general",
        "Governors General|governor general",
        "attorneys at law|attorney at law",
        "Courts of Appeal|court of appeal"
      })
  public void rule08(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 2: words that do not inflect")
  @CsvSource(
      delimiter = '|',
      value = {
        "fish|fish",
        "swordfish|swordfish",
        "goldfish|goldfish",
        "travois|travois",
        "sheep|sheep",
        "bighorn sheep|bighorn sheep",
        "deer|deer",
        "reindeer|reindeer",
        "chickenpox|chickenpox",
        "smallpox|smallpox",
        "bronchitis|bronchitis",
        "arthritis|arthritis",
        "Chinese|chinese",
        "Japanese|japanese",
        "Portuguese|portuguese",
        "Viennese|viennese"
      })
  public void rule09(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 12: the plural adds s")
  @CsvSource(
      delimiter = '|',
      value = {
        "cats|cat",
        "programmes|programme",
        "trees|tree",
        "bags|bag",
        "clams|clam",
        "errors|error",
        "orders|order"
      })
  public void rule10(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Algorithm 1, step 4 and Table A.1: irregular nouns")
  @CsvSource(
      delimiter = '|',
      value = {
        "oxen|ox",
        "children|child",
        "mongooses|mongoose",
        "moneys|money",
        "monies|money",
        "brothers|brother",
        "brethren|brother",
        "cows|cow",
        "kine|cow",
        "beefs|beef",
        "beeves|beef",
        "mythoi|mythos",
        "octopuses|octopus",
        "octopodes|octopus",
        "ephemerides|ephemeris"
      })
  public void rule11(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Text of the paper: anglicized and classical plurals of the same word")
  @CsvSource(
      delimiter = '|',
      value = {
        "ganglions|ganglion",
        "ganglia|ganglion",
        "bastions|bastion",
        "appendices|appendix",
        "appendixes|appendix",
        "ignoramuses|ignoramus",
        "statuses|status",
        "status|status",
        "criterions|criterion",
        "mediums|medium",
        "formulas|formula",
        "formulae|formula",
        "indexes|index",
        "matrixes|matrix",
        "hoofs|hoof",
        "hooves|hoof",
        "mouses|mouse",
        "basses|bass",
        "thoughts|thought"
      })
  public void rule12(final String plural, final String singular) {
    assertThat(Singularizer.singularize(plural), is(singular));
  }
}

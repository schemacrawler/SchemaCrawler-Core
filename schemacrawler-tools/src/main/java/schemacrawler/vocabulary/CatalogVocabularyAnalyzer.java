/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schema.Catalog;
import us.fatehi.utility.database.IgnoreSystemWords;
import us.fatehi.utility.string.StringFormat;

/**
 * Analyzes the names of the objects in a catalog to find its {@link Vocabulary}, with no dictionary
 * and no knowledge of any language. Composites, such as {@code business entity}, are pairs of words
 * that almost always occur together. They are found first, among the words that pass the credit and
 * prefix filters and are not system words, so that a word which is dropped on its own, such as
 * {@code name} or {@code number}, can still be part of a composite. A composite is then dropped if
 * it is generic as a whole, such as {@code modified date} in the columns of many tables.
 *
 * <p>The filters then decide which single words are kept. They are independent of each other: each
 * reads the names and only removes words, so the order in which they run does not matter. Ranking
 * and trust come after them, in this order:
 *
 * <ol>
 *   <li>Credit: keep a word only if it appears inside a name with two or more segments.
 *   <li>Prefixes: drop a word that starts a large share of the names of one kind of object.
 *   <li>Generic: drop a word used in the columns of many tables that is never in a table or routine
 *       name.
 *   <li>Ignored: drop a system word that carries no meaning, such as {@code null} or {@code
 *       rowguid}, and a class word that names the kind of value, such as {@code number} or {@code
 *       type}, or its standard abbreviation.
 *   <li>Rank: count the distinct objects using each remaining word and composite, and drop rare
 *       ones, and words that never occur without one of their composites.
 *   <li>Trust: trust the result only if enough words survive and they cover enough tables.
 * </ol>
 */
final class CatalogVocabularyAnalyzer {

  private static final Logger LOGGER = Logger.getLogger(CatalogVocabularyAnalyzer.class.getName());

  /**
   * Analyzes the names in a catalog.
   *
   * @param catalog Catalog to read the object names from
   * @return Vocabulary, which may not be trusted
   */
  static Vocabulary analyze(final Catalog catalog) {
    return analyze(catalog, VocabularyThresholds.DEFAULT);
  }

  static Vocabulary analyze(final Catalog catalog, final VocabularyThresholds thresholds) {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(thresholds, "No thresholds provided");
    final Names names = CatalogNames.read(catalog);
    final CatalogVocabularyAnalyzer analyzer = new CatalogVocabularyAnalyzer(names, thresholds);
    return analyzer.vocabulary();
  }

  /**
   * The share of tables that use a surviving term. A table uses a term when the term is in its own
   * name, or in the name of anything it contains, such as a column, a constraint, an index or a
   * trigger, so a term that is only in the name of a routine does not cover any table.
   */
  static double tableCoverage(final Names names, final Vocabulary vocabulary) {
    final int tableCount = names.tableCount();
    if (tableCount == 0) {
      return 0;
    }
    int covered = 0;
    for (final NamedItem table : names.itemsOfKind(ObjectKind.TABLE)) {
      if (!vocabulary.termsOf(table.key()).isEmpty()) {
        covered++;
      }
    }
    return (double) covered / tableCount;
  }

  private final Names names;
  private final VocabularyThresholds thresholds;

  private CatalogVocabularyAnalyzer(final Names names, final VocabularyThresholds thresholds) {
    this.names = requireNonNull(names, "No names provided");
    this.thresholds = requireNonNull(thresholds, "No thresholds provided");
  }

  private Vocabulary vocabulary() {
    final Set<String> namedStems =
        new CreditFilter(names)
            .andThen(new PrefixFilter(names, thresholds))
            .apply(names.allStems());

    final Set<String> detected =
        new CompositeTermDetector(names)
            .detect(new IgnoredWordFilter(new IgnoreSystemWords()).apply(namedStems));
    final Set<String> composites =
        new GenericWordFilter(names, thresholds, CompositeTermDetector::composites).apply(detected);
    final Set<String> stems =
        new GenericWordFilter(names, thresholds).andThen(new IgnoredWordFilter()).apply(namedStems);

    final Vocabulary ranked = new TermRanker(thresholds).rank(names, stems, composites);
    final int termCount = ranked.size();
    final double coverage = tableCoverage(names, ranked);
    final boolean trusted =
        termCount >= thresholds.minTermCount() && coverage >= thresholds.minTableCoverage();

    final Vocabulary vocabulary = ranked.withTrusted(trusted);
    LOGGER.log(
        Level.INFO,
        new StringFormat("Schema vocabulary: table coverage <%.2f>, %s", coverage, vocabulary));

    return vocabulary;
  }
}

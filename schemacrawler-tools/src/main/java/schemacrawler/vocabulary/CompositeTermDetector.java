/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import schemacrawler.schema.NamedObjectKey;

/**
 * Finds composite terms: ordered pairs of words in consecutive segments of a name, which almost
 * always occur together, such as {@code business entity}. A composite is the two words as written,
 * joined by a space. Words are not singularized, so {@code order item} and {@code order items} are
 * different composites.
 */
final class CompositeTermDetector {

  /** A composite of two words of a name. */
  record Pair(String first, String second, String firstStem, String secondStem) {

    Pair(final Token first, final Token second) {
      this(
          requireNonNull(first, "No first token provided").word(),
          requireNonNull(second, "No second token provided").word(),
          first.stem(),
          second.stem());
    }

    String composite() {
      return first + " " + second;
    }
  }

  private static final int MIN_OWNERS = 5;

  /** Share of the owners of the less common word that have to use the pair. */
  private static final double MIN_SHARE = 0.95;

  /**
   * The pairs of kept words that are next to each other in a name, and are in consecutive segments.
   *
   * @param item Name to read the words from
   * @param stems Stems of the words to keep
   */
  static List<Pair> adjacentPairs(final NamedItem item, final Set<String> stems) {
    final List<Token> tokens = item.tokenization().tokens();
    final List<Pair> pairs = new ArrayList<>();
    for (int i = 1; i < tokens.size(); i++) {
      final Token first = tokens.get(i - 1);
      final Token second = tokens.get(i);
      if (second.segment() == first.segment() + 1
          && stems.contains(first.stem())
          && stems.contains(second.stem())) {
        pairs.add(new Pair(first, second));
      }
    }
    return pairs;
  }

  /** All the pairs in a name, as composites, whether or not they are detected. */
  static Set<String> composites(final NamedItem item) {
    return adjacentPairs(item, item.stems()).stream()
        .map(Pair::composite)
        .collect(Collectors.toUnmodifiableSet());
  }

  private final Names names;

  CompositeTermDetector(final Names names) {
    this.names = requireNonNull(names, "No names provided");
  }

  /**
   * Finds the composites among the kept words.
   *
   * @param stems Stems of the words to keep
   * @return Composites, which cannot be modified
   */
  Set<String> detect(final Set<String> stems) {
    requireNonNull(stems, "No stems provided");
    final Map<String, Set<NamedObjectKey>> ownersByWord = new HashMap<>();
    final Map<Pair, Set<NamedObjectKey>> ownersByPair = new HashMap<>();
    for (final NamedItem item : names.items()) {
      for (final Token token : item.tokenization().tokens()) {
        ownersByWord.computeIfAbsent(token.word(), key -> new HashSet<>()).add(item.parentKey());
      }
      for (final Pair pair : adjacentPairs(item, stems)) {
        ownersByPair.computeIfAbsent(pair, key -> new HashSet<>()).add(item.parentKey());
      }
    }

    final Set<String> composites = new HashSet<>();
    for (final Map.Entry<Pair, Set<NamedObjectKey>> entry : ownersByPair.entrySet()) {
      final Pair pair = entry.getKey();
      final int pairOwners = entry.getValue().size();
      final int lessCommonOwners =
          Math.min(ownersByWord.get(pair.first()).size(), ownersByWord.get(pair.second()).size());
      if (pairOwners >= MIN_OWNERS && pairOwners >= MIN_SHARE * lessCommonOwners) {
        composites.add(pair.composite());
      }
    }
    return Set.copyOf(composites);
  }
}

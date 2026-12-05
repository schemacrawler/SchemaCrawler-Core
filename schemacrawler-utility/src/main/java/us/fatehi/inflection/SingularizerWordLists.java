/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.inflection;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import us.fatehi.utility.ioresource.ClasspathInputResource;

/**
 * The word lists that {@link Singularizer} needs, each read from its own text resource in the
 * directory {@code singular-inflections}. A resource has one entry on each line, in lowercase.
 * Blank lines and lines that start with {@code #} are ignored. The {@code irregular} resource has a
 * {@code plural=singular} pair on each line, and every other resource has one word on each line.
 *
 * <p>The resources for the classical plurals of Latin and Greek words, such as {@code a-ae.txt} and
 * {@code um-a.txt}, are named for the ending of the singular and the ending of the plural. Their
 * categories are those of Appendix A in Damian Conway, <a href=
 * "https://blob.perl.org/tpc/1998/User_Applications/Algorithmic%20Approach%20Plurals/Algorithmic_Plurals.html">An
 * Algorithmic Approach to English Pluralization</a>, The Perl Conference, 1998. Each of these lists
 * holds singular words, and the plural of each is built by replacing the singular ending with the
 * plural ending.
 */
final class SingularizerWordLists {

  private static final String RESOURCE_PATH = "singular-inflections/";

  /** Classical plurals: resource name, singular ending, plural ending. */
  private static final String[][] CLASSICAL = {
    {"a-ae", "a", "ae"},
    {"a-ata", "a", "ata"},
    {"en-ina", "en", "ina"},
    {"ex-ices", "ex", "ices"},
    {"is-ides", "is", "ides"},
    {"nx-nges", "nx", "nges"},
    {"o-i", "o", "i"},
    {"on-a", "on", "a"},
    {"um-a", "um", "a"},
    {"us-i", "us", "i"},
    {"us-us", "us", "us"},
    {"add-i", "", "i"},
    {"add-im", "", "im"}
  };

  /** Prepositions that join the words of a compound, such as {@code mothers-in-law}. */
  private static final Set<String> PREPOSITIONS =
      Set.of("in", "of", "to", "at", "for", "on", "by", "with", "from", "over", "under");

  /** Classical lists of words whose anglicized plural ends in {@code es}, so they end in s. */
  private static final Set<String> SINGULAR_ENDING_IN_S = Set.of("is-ides", "us-i", "us-us");

  /**
   * Builds the plural of each singular word, by replacing its ending.
   *
   * @throws IllegalArgumentException If a word does not have the singular ending
   */
  static Map<String, String> classicalPlurals(
      final Set<String> words,
      final String singularEnding,
      final String pluralEnding,
      final String source) {
    final Map<String, String> plurals = new HashMap<>();
    for (final String word : words) {
      if (!word.endsWith(singularEnding)) {
        throw new IllegalArgumentException(
            "Word list <%s>: <%s> does not end in <%s>".formatted(source, word, singularEnding));
      }
      final String plural =
          word.substring(0, word.length() - singularEnding.length()) + pluralEnding;
      if (!plural.equals(word)) {
        plurals.put(plural, word);
      }
    }
    return plurals;
  }

  /** Reads the word lists from the classpath resources. */
  static SingularizerWordLists load() {
    final Map<String, String> irregular = new HashMap<>();
    final Set<String> singularS = new HashSet<>(readWords("singular-s"));
    for (final String[] category : CLASSICAL) {
      final Set<String> words = readWords(category[0]);
      irregular.putAll(classicalPlurals(words, category[1], category[2], category[0]));
      if (SINGULAR_ENDING_IN_S.contains(category[0])) {
        singularS.addAll(words);
      }
    }
    irregular.putAll(readPairs("irregular"));
    return new SingularizerWordLists(
        Map.copyOf(irregular),
        readWords("invariant"),
        Set.copyOf(singularS),
        readWords("f"),
        readWords("ie"),
        readWords("o"),
        readWords("che"),
        readWords("men"));
  }

  /**
   * Reads pairs, one {@code plural=singular} on each line.
   *
   * @param reader Reader of the text, which is not closed
   * @param source Name of the source, used in error messages
   * @throws IllegalArgumentException If a line is not a pair with a word on both sides
   */
  static Map<String, String> parsePairs(final BufferedReader reader, final String source)
      throws IOException {
    requireNonNull(reader, "No reader provided");
    final Map<String, String> pairs = new HashMap<>();
    int lineNumber = 0;
    String line;
    while ((line = reader.readLine()) != null) {
      lineNumber++;
      final String entry = entryOf(line);
      if (entry == null) {
        continue;
      }
      final int separator = entry.indexOf('=');
      if (separator < 1 || separator == entry.length() - 1 || hasSpace(entry)) {
        throw error(source, lineNumber, "not a plural=singular pair <%s>".formatted(entry));
      }
      pairs.put(entry.substring(0, separator), entry.substring(separator + 1));
    }
    return pairs;
  }

  /**
   * Reads words, one on each line.
   *
   * @param reader Reader of the text, which is not closed
   * @param source Name of the source, used in error messages
   * @throws IllegalArgumentException If a line holds more than one word, or a pair
   */
  static Set<String> parseWords(final BufferedReader reader, final String source)
      throws IOException {
    requireNonNull(reader, "No reader provided");
    final Set<String> words = new HashSet<>();
    int lineNumber = 0;
    String line;
    while ((line = reader.readLine()) != null) {
      lineNumber++;
      final String entry = entryOf(line);
      if (entry == null) {
        continue;
      }
      if (hasSpace(entry) || entry.indexOf('=') >= 0) {
        throw error(source, lineNumber, "not a single word <%s>".formatted(entry));
      }
      words.add(entry);
    }
    return words;
  }

  /** The lowercase entry on a line, or null for a blank line or a comment. */
  private static String entryOf(final String line) {
    final String trimmed = line.strip();
    if (trimmed.isEmpty() || trimmed.codePointAt(0) == '#') {
      return null;
    }
    return trimmed.toLowerCase(Locale.ROOT);
  }

  private static IllegalArgumentException error(
      final String source, final int lineNumber, final String message) {
    return new IllegalArgumentException(
        "Word list <%s>, line %d: %s".formatted(source, lineNumber, message));
  }

  private static boolean hasSpace(final String entry) {
    return entry.codePoints().anyMatch(Character::isWhitespace);
  }

  private static Map<String, String> readPairs(final String name) {
    final String resource = RESOURCE_PATH + name + ".txt";
    try (final BufferedReader reader =
        new ClasspathInputResource(resource).openNewInputReader(UTF_8)) {
      return Map.copyOf(parsePairs(reader, resource));
    } catch (final IOException e) {
      throw new UncheckedIOException("Cannot read word list <%s>".formatted(resource), e);
    }
  }

  private static Set<String> readWords(final String name) {
    final String resource = RESOURCE_PATH + name + ".txt";
    try (final BufferedReader reader =
        new ClasspathInputResource(resource).openNewInputReader(UTF_8)) {
      return Set.copyOf(parseWords(reader, resource));
    } catch (final IOException e) {
      throw new UncheckedIOException("Cannot read word list <%s>".formatted(resource), e);
    }
  }

  private final Map<String, String> irregular;
  private final Set<String> invariant;
  private final Set<String> singularS;
  private final Set<String> f;
  private final Set<String> ie;
  private final Set<String> o;
  private final Set<String> che;
  private final Set<String> men;

  private SingularizerWordLists(
      final Map<String, String> irregular,
      final Set<String> invariant,
      final Set<String> singularS,
      final Set<String> f,
      final Set<String> ie,
      final Set<String> o,
      final Set<String> che,
      final Set<String> men) {
    this.irregular = irregular;
    this.invariant = invariant;
    this.singularS = singularS;
    this.f = f;
    this.ie = ie;
    this.o = o;
    this.che = che;
    this.men = men;
  }

  /** Singular words that end in {@code che}, whose plurals end in {@code ches}. */
  Set<String> che() {
    return che;
  }

  /** Singular words that end in {@code f} or {@code fe}, whose plurals end in {@code ves}. */
  Set<String> f() {
    return f;
  }

  /** Singular words that end in {@code ie}, whose plurals end in {@code ies}. */
  Set<String> ie() {
    return ie;
  }

  /** Words that are the same in the singular and the plural, or that have no plural. */
  Set<String> invariant() {
    return invariant;
  }

  /** Irregular plurals, each mapped to its singular. */
  Map<String, String> irregular() {
    return irregular;
  }

  /** Singular words that end in {@code men}. */
  Set<String> men() {
    return men;
  }

  /** Singular words that end in {@code o}, whose plurals end in {@code oes}. */
  Set<String> o() {
    return o;
  }

  /** Prepositions that join the words of a compound. These are not read from a resource. */
  Set<String> prepositions() {
    return PREPOSITIONS;
  }

  /** Singular words that end in {@code s}. */
  Set<String> singularS() {
    return singularS;
  }
}

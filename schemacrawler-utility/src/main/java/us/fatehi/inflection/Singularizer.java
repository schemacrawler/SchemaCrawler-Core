/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.inflection;

import java.util.Locale;
import us.fatehi.utility.UtilityMarker;

/**
 * Turns the plural form of an English word into its singular form. It is meant for the words used
 * in database names, so that the singular and plural forms of a word are treated as the same word.
 * It uses no dictionary and no regular expressions: it drops the plural ending, and a short list of
 * rules and the word lists in the resources in the directory {@code singular-inflections} handle
 * the exceptions. A word that is not in a list and has no plural ending is returned as it is. The
 * result is always in lowercase, so that words that differ only in case have the same singular. The
 * word is read as Unicode code points, not as {@code char} values.
 *
 * <p>The categories of plural, and many of the rules and words, are inverted from Damian Conway, <a
 * href=
 * "https://blob.perl.org/tpc/1998/User_Applications/Algorithmic%20Approach%20Plurals/Algorithmic_Plurals.html">An
 * Algorithmic Approach to English Pluralization</a>, The Perl Conference, 1998, which describes the
 * Perl module Lingua::EN::Inflect. The paper forms plurals from singulars; this class goes the
 * other way, and only for nouns, because the words in database names are nouns. It does not inflect
 * pronouns, verbs, adjectives or genitives, which the paper also covers. Where the paper and the
 * use of words in database names differ, database names win: {@code data}, {@code media} and {@code
 * agenda} are singular, and {@code bases} is the plural of {@code base}, not of {@code basis}.
 */
@UtilityMarker
public final class Singularizer {

  private static final SingularizerWordLists WORDS = SingularizerWordLists.load();

  /**
   * Return the singular form of a word, in lowercase.
   *
   * @param word The word, in any case, which may be null
   * @return The singular word in lowercase, or null if the word is null
   */
  public static String singularize(final String word) {
    if (word == null) {
      return null;
    }
    final String lower = word.toLowerCase(Locale.ROOT);
    if (lower.codePointCount(0, lower.length()) < 3) {
      return lower;
    }

    final String compound = singularizeCompound(lower);
    if (compound != null) {
      return compound;
    }

    final String irregular = WORDS.irregular().get(lower);
    if (irregular != null) {
      return irregular;
    }
    if (WORDS.invariant().contains(lower) || WORDS.singularS().contains(lower)) {
      return lower;
    }
    if (lower.endsWith("eaux") || lower.endsWith("ieux")) {
      // Words such as chateaux and milieux, from French
      return dropEnd(lower, 1);
    }
    if (lower.endsWith("aux")) {
      // Words such as animaux and journaux, from French, where -al becomes -aux
      return dropEnd(lower, 2) + "l";
    }
    if (lower.endsWith("zoa")) {
      // Words such as protozoa, from Greek
      return dropEnd(lower, 1) + "on";
    }
    if (lower.endsWith("men")) {
      return WORDS.men().contains(lower) ? lower : dropEnd(lower, 2) + "an";
    }
    if (!lower.endsWith("s") || isSingularEndingInS(lower)) {
      return lower;
    }
    if (lower.endsWith("es")
        && WORDS.singularS().contains(lower.substring(0, lower.length() - 2))) {
      return dropEnd(lower, 2);
    }
    return singularizeBySuffix(lower);
  }

  private static String dropEnd(final String word, final int count) {
    return word.substring(0, word.length() - count);
  }

  private static boolean isCompoundTail(final String tail) {
    if ("general".equals(tail)) {
      return true;
    }
    for (final String preposition : WORDS.prepositions()) {
      if (tail.length() > preposition.length()
          && tail.startsWith(preposition)
          && isSeparator(tail.codePointAt(preposition.length()))) {
        return true;
      }
    }
    return false;
  }

  /**
   * Whether a code point separates the words of a compound: white space, a Unicode space separator
   * such as a no-break space, or a dash such as a hyphen.
   */
  private static boolean isSeparator(final int codePoint) {
    return Character.isWhitespace(codePoint)
        || Character.isSpaceChar(codePoint)
        || Character.getType(codePoint) == Character.DASH_PUNCTUATION;
  }

  /**
   * Endings that mark a singular word, such as {@code address}, {@code virus}, {@code basis},
   * {@code travois}.
   */
  private static boolean isSingularEndingInS(final String lower) {
    return lower.endsWith("ss")
        || lower.endsWith("us")
        || lower.endsWith("sis")
        || lower.endsWith("itis")
        || lower.endsWith("ois");
  }

  private static String singularizeBySuffix(final String lower) {
    final int length = lower.length();
    if (lower.endsWith("ies")) {
      final String base = lower.substring(0, length - 3);
      if (length <= 4 || WORDS.ie().contains(base + "ie")) {
        return dropEnd(lower, 1);
      }
      return base + "y";
    }
    if (lower.endsWith("ves")) {
      final String base = lower.substring(0, length - 3);
      if (WORDS.f().contains(base + "f")) {
        return base + "f";
      }
      if (WORDS.f().contains(base + "fe")) {
        return base + "fe";
      }
      return dropEnd(lower, 1);
    }
    if (lower.endsWith("sses")
        || lower.endsWith("xes")
        || lower.endsWith("shes")
        || lower.endsWith("zzes")) {
      return dropEnd(lower, 2);
    }
    if (lower.endsWith("ches")) {
      return WORDS.che().contains(lower.substring(0, length - 1))
          ? dropEnd(lower, 1)
          : dropEnd(lower, 2);
    }
    if (lower.endsWith("oes")) {
      return WORDS.o().contains(lower.substring(0, length - 2))
          ? dropEnd(lower, 2)
          : dropEnd(lower, 1);
    }
    if (lower.endsWith("trices")) {
      // Words such as aviatrices, matrices
      return dropEnd(lower, 4) + "ix";
    }
    if (lower.endsWith("yses")) {
      return dropEnd(lower, 2) + "is";
    }
    return dropEnd(lower, 1);
  }

  /**
   * Singularizes the first word of a compound such as {@code mothers-in-law} or {@code postmasters
   * general}, which has a preposition or {@code general} after the first word. Returns null for any
   * other word.
   */
  private static String singularizeCompound(final String lower) {
    int next = 0;
    while (next < lower.length()) {
      final int index = next;
      final int separator = lower.codePointAt(index);
      next += Character.charCount(separator);
      if (index > 0
          && next < lower.length()
          && isSeparator(separator)
          && isCompoundTail(lower.substring(next))) {
        return singularize(lower.substring(0, index)) + lower.substring(index);
      }
    }
    return null;
  }

  private Singularizer() {
    // Utility class
  }
}

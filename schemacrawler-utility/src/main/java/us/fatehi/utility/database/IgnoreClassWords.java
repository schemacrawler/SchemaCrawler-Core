/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static us.fatehi.utility.Utility.isBlank;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import us.fatehi.inflection.Singularizer;
import us.fatehi.utility.IOUtility;

/**
 * Tells whether a single word is a class word: a word from database modeling standards that names
 * the kind of value, and not the thing it describes, such as {@code number} in {@code
 * invoice_number}, or the standard abbreviation of one, such as {@code stat} for {@code status}.
 * The class words and abbreviations are read from the {@value #RESOURCE} resource, with one record
 * for each line, and are compared without regard to letter case. A word matches if it, or its
 * singular form, is a class word, so {@code Numbers} matches too. The list is in English, so other
 * languages are unaffected.
 */
public final class IgnoreClassWords implements Predicate<String> {

  /**
   * One line of the class word resource.
   *
   * @param classWord The class word, such as {@code number}
   * @param abbreviation The standard abbreviation, such as {@code num}
   * @param category The category of the class word, such as {@code Label}
   * @param example An example of a name that uses the class word, such as {@code Invoice_Number}
   */
  public record ClassWord(String classWord, String abbreviation, String category, String example) {}

  static final String RESOURCE = "/class-words.csv";

  private static final int FIELD_COUNT = 4;

  private static final Set<String> CLASS_WORD_STEMS = stemsOf(readClassWords());

  /**
   * Reads the class words from the resource. The first line is a header and is skipped, and blank
   * lines are ignored.
   *
   * @return Class words, one for each line of the resource
   */
  public static List<ClassWord> readClassWords() {
    final String text = IOUtility.readResourceFully(RESOURCE);
    if (isBlank(text)) {
      throw new IllegalStateException("Cannot read class words from <%s>".formatted(RESOURCE));
    }
    final List<ClassWord> classWords = new ArrayList<>();
    final String[] lines = text.split("\\R");
    for (int i = 1; i < lines.length; i++) {
      final String line = lines[i];
      if (isBlank(line)) {
        continue;
      }
      final String[] fields = line.split(",", -1);
      if (fields.length != FIELD_COUNT) {
        throw new IllegalStateException(
            "Bad class word line %d in <%s>: <%s>".formatted(i + 1, RESOURCE, line));
      }
      classWords.add(
          new ClassWord(fields[0].trim(), fields[1].trim(), fields[2].trim(), fields[3].trim()));
    }
    return List.copyOf(classWords);
  }

  /**
   * The normalized lowercase singular forms of the class words and abbreviations.
   *
   * @param classWords Class words to read the words and abbreviations from
   * @return Singular forms, in lowercase
   */
  static Set<String> stemsOf(final List<ClassWord> classWords) {
    final Set<String> stems = new HashSet<>();
    for (final ClassWord classWord : classWords) {
      addStem(stems, classWord.classWord());
      addStem(stems, classWord.abbreviation());
    }
    return Set.copyOf(stems);
  }

  private static void addStem(final Set<String> stems, final String word) {
    if (isBlank(word)) {
      return;
    }
    stems.add(Singularizer.singularize(normalize(word)));
  }

  private static String normalize(final String word) {
    return Normalizer.normalize(word.strip().toLowerCase(Locale.ROOT), Form.NFKC);
  }

  /**
   * Checks whether a word is a class word or an abbreviation of one, without regard to letter case.
   *
   * @param word A single word or the singular form of a word, which may be null or blank
   * @return True if the word is a class word or abbreviation, and false for any other, null or
   *     blank word
   */
  @Override
  public boolean test(final String word) {
    if (isBlank(word)) {
      return false;
    }
    final String normalizedWord = normalize(word);
    return CLASS_WORD_STEMS.contains(normalizedWord)
        || CLASS_WORD_STEMS.contains(Singularizer.singularize(normalizedWord));
  }
}

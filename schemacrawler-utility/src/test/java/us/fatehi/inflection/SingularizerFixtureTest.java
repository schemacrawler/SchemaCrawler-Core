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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import us.fatehi.utility.ioresource.ClasspathInputResource;

/**
 * Checks that the plurals of common English nouns are singularized. The pairs are in a data file,
 * so that a missing word is added there, and in the word lists of the singularizer, without
 * changing code.
 */
public class SingularizerFixtureTest {

  private static Map<String, String> readPairs() throws IOException {
    final Map<String, String> pairs = new LinkedHashMap<>();
    try (final BufferedReader reader =
        new ClasspathInputResource("us/fatehi/inflection/singularizer-fixture.txt")
            .openNewInputReader(UTF_8)) {
      String line;
      while ((line = reader.readLine()) != null) {
        final String trimmed = line.strip();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
          continue;
        }
        for (final String entry : trimmed.split("\s+")) {
          final int separator = entry.indexOf('=');
          if (separator < 0) {
            pairs.put(entry, entry + "s");
          } else {
            pairs.put(entry.substring(0, separator), entry.substring(separator + 1));
          }
        }
      }
    }
    return pairs;
  }

  @Test
  @DisplayName("The plurals of common nouns are singularized")
  public void singularizesCommonNouns() throws IOException {
    final Map<String, String> pairs = readPairs();
    assertThat(pairs.size(), greaterThan(600));

    final List<String> failures = new ArrayList<>();
    for (final Map.Entry<String, String> pair : pairs.entrySet()) {
      final String singular = pair.getKey();
      final String plural = pair.getValue();
      final String result = Singularizer.singularize(plural);
      if (!singular.equals(result)) {
        failures.add("%s -> %s, expected %s".formatted(plural, result, singular));
      }
      // The singular form is stable
      final String again = Singularizer.singularize(singular);
      if (!singular.equals(again)) {
        failures.add("singular %s -> %s, expected no change".formatted(singular, again));
      }
    }

    assertThat(failures.toString(), failures.isEmpty(), is(true));
  }
}

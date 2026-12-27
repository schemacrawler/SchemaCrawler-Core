/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static java.lang.System.lineSeparator;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

import org.junit.jupiter.api.Test;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schema.IdentifiersBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.yaml.YAMLMapper;
import us.fatehi.utility.property.BaseProductVersion;

public class CrawlInfoYamlTest {

  private static CrawlInfo crawlInfo(final String title) {
    return new ImmutableCrawlInfo(
        title,
        new BaseProductVersion("TestDB", "v1.0"),
        new BaseProductVersion("TestDB JDBC Driver", "v2.0"),
        IdentifiersBuilder.builder().toOptions());
  }

  @Test
  public void blankValuesAreStillWritten() {
    final String text = crawlInfo("").toString();

    assertThat(text, containsString("  title: \"\"" + lineSeparator()));
    assertThat(text, containsString("    fingerprint: \"\"" + lineSeparator()));
  }

  @Test
  public void controlCharacterIsEscaped() throws JacksonException {
    final String title = "a\tb";
    final String text = crawlInfo(title).toString();

    assertThat(text, containsString("  title: \"a\\tb\"" + lineSeparator()));
    assertThat(text, not(containsString("\t")));
    assertThat(
        YAMLMapper.builder().build().readTree(text).get("crawl-info").get("title").asString(),
        is(title));
  }

  @Test
  public void keysUnderCrawlInfoNodeInOrder() {
    final String[] lines = crawlInfo("Title").toString().split(lineSeparator(), -1);
    final String[] scalarKeys = {
      "runId: \"",
      "title: \"Title\"",
      "crawlTimestamp: \"",
      "schemaCrawlerVersion: \"",
      "databaseVersion: \"TestDB v1.0\"",
      "jdbcDriverVersion: \"TestDB JDBC Driver v2.0\"",
      "operatingSystemVersion: \"",
      "jvmVersion: \""
    };
    final String[] fingerprintKeys = {
      "databaseSystemIdentifier: \"", "hostClassification: \"", "fingerprint: \"", "confidence: \""
    };

    assertThat(lines.length, is(15));
    assertThat(lines[0], is("crawl-info:"));
    for (int i = 1; i < lines.length - 1; i++) {
      assertThat(lines[i], startsWith("  "));
    }
    for (int i = 0; i < scalarKeys.length; i++) {
      assertThat(lines[i + 1], startsWith("  " + scalarKeys[i]));
    }
    assertThat(lines[9], is("  databaseServerFingerprint:"));
    for (int i = 0; i < fingerprintKeys.length; i++) {
      assertThat(lines[i + 10], startsWith("    " + fingerprintKeys[i]));
    }
    assertThat(lines[14], is(""));
  }

  @Test
  public void specialCharactersAreEscaped() throws JacksonException {
    final String title = "a \"quote\" \\ back: colon # hash";
    final String text = crawlInfo(title).toString();

    assertThat(
        YAMLMapper.builder().build().readTree(text).get("crawl-info").get("title").asString(),
        is(title));
  }
}

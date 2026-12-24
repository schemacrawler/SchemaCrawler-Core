/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.options;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

public class OutputFormatStateTest {

  @Test
  public void testOutputFormatState() {
    final OutputFormatState state =
        new OutputFormatState("html", "HTML output format", "htm", "HTML");

    assertAll(
        () -> assertThat(state.getFormat(), is("html")),
        () -> assertThat(state.getDescription(), is("HTML output format")),
        () -> assertThat(state.getFormats(), contains("html", "htm", "HTML")),
        () -> assertThat(state.isSupportedFormat("html"), is(true)),
        () -> assertThat(state.isSupportedFormat("htm"), is(true)),
        () -> assertThat(state.isSupportedFormat("HTML"), is(true)),
        () -> assertThat(state.isSupportedFormat("Html"), is(true)),
        () -> assertThat(state.isSupportedFormat("text"), is(false)),
        () -> assertThat(state.toString(), containsString("html")),
        () -> assertThat(state.toString(), containsString("HTML output format")));
  }

  @Test
  public void testOutputFormatStateInvalid() {
    assertAll(
        () ->
            assertThrows(IllegalArgumentException.class, () -> new OutputFormatState(null, "desc")),
        () -> assertThrows(IllegalArgumentException.class, () -> new OutputFormatState("", "desc")),
        () ->
            assertThrows(IllegalArgumentException.class, () -> new OutputFormatState("fmt", null)),
        () -> assertThrows(IllegalArgumentException.class, () -> new OutputFormatState("fmt", "")));
  }

  @Test
  public void testOutputFormatStateWithNulls() {
    final OutputFormatState state =
        new OutputFormatState("json", "JSON output format", (String[]) null);

    assertAll(
        () -> assertThat(state.getFormat(), is("json")),
        () -> assertThat(state.getFormats(), contains("json")),
        () -> assertThat(state.isSupportedFormat("json"), is(true)));
  }
}

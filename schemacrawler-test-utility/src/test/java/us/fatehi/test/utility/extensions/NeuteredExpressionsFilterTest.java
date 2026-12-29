/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.test.utility.extensions;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class NeuteredExpressionsFilterTest {

  private final NeuteredExpressionsFilter filter = new NeuteredExpressionsFilter();

  @Test
  public void serverFingerprintIsNeutered() {
    assertEquals(
        "  , \"confidence\" : \"HIGH\"",
        filter.apply("  \"fingerprint\" : \"ab12\", \"confidence\" : \"HIGH\""));
  }

  @Test
  public void otherFieldsAreKept() {
    final String line = "{\"name\":\"server\",\"value\":\"fingerprint\"}";
    assertEquals(line, filter.apply(line));
  }
}

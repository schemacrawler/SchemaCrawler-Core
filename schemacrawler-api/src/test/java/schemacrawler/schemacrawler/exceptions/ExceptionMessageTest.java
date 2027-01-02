/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schemacrawler.exceptions;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.io.IOException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ExceptionMessageTest {

  @Test
  @DisplayName("Control and formatting characters are replaced in exception messages")
  public void unprintableCharacters() {
    final String text = "a\u001bb\u202ec\rd\r\n\te";
    final String cleaned = "a b c d\r\n\te";

    assertThat(new ExecutionRuntimeException(text).getMessage(), is(cleaned));
    assertThat(
        new ExecutionRuntimeException("x", new IOException(text)).getMessage(),
        is("x: " + cleaned));
    assertThat(new ExecutionRuntimeException(new IOException(text)).getMessage(), is(cleaned));
    assertThat(new WrappedSQLException(text, null).getMessage(), is(cleaned));
  }
}

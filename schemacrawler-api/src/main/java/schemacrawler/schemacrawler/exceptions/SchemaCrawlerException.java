/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schemacrawler.exceptions;

import static schemacrawler.schemacrawler.exceptions.ExceptionUtility.makeExceptionMessage;

import java.io.Serial;

public abstract class SchemaCrawlerException extends RuntimeException {

  @Serial private static final long serialVersionUID = 3257848770627713076L;

  public SchemaCrawlerException(final String message) {
    super(makeExceptionMessage(message));
  }

  public SchemaCrawlerException(final String message, final Throwable cause) {
    super(makeExceptionMessage(message, cause), cause);
  }

  public SchemaCrawlerException(final Throwable cause) {
    super(makeExceptionMessage(null, cause), cause);
  }
}

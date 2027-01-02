/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schemacrawler.exceptions;

import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.replaceUnprintable;

import us.fatehi.utility.UtilityMarker;

@UtilityMarker
public class ExceptionUtility {

  /**
   * Checks whether a failure was caused by running out of thread stack.
   *
   * @param throwable Failure, which may be null
   * @return Whether a stack overflow is the failure, or one of its causes
   */
  public static boolean isStackOverflow(final Throwable throwable) {
    for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
      if (cause instanceof StackOverflowError) {
        return true;
      }
    }
    return false;
  }

  /** Makes the message for an exception that has no cause. */
  static String makeExceptionMessage(final String message) {
    return makeExceptionMessage(message, null);
  }

  /**
   * Makes the message for an exception. Control and formatting characters are replaced, since the
   * message can have text from a file or a database, and may be shown on a terminal. Tabs and line
   * breaks are kept.
   */
  static String makeExceptionMessage(final String message, final Throwable cause) {
    return replaceUnprintable(combineMessages(message, cause), " ");
  }

  private static String combineMessages(final String message, final Throwable cause) {
    final String causeMessage;
    if (cause == null) {
      causeMessage = "";
    } else {
      causeMessage = cause.getMessage();
    }

    // If the override message is blank, use the cause message, even if the cause
    // message is null
    if (isBlank(message)) {
      return causeMessage;
    }
    // If the cause message is blank, use the override message, even if the it is
    // null
    // Do not use a combined message for known exceptions, since they may already be
    // mapped
    if (isBlank(causeMessage)
        || cause instanceof SchemaCrawlerException
        || cause instanceof WrappedSQLException) {
      return message;
    }
    // Use a combined message
    return message + ": " + causeMessage;
  }

  private ExceptionUtility() {
    // Prevent instantiation
  }
}

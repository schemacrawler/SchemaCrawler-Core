/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.test.utility.extensions;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.SimpleFormatter;
import java.util.regex.Pattern;

/**
 * Stores application log records at CONFIG and more severe levels.
 *
 * <p>Pattern matching searches within formatted messages; anchoring a pattern can require a full
 * message match. Capture is process-global and tests using {@link CaptureLogs} must not run in
 * parallel.
 */
public class CapturedLogs extends Handler implements Iterable<LogRecord> {

  private final List<LogRecord> logs;
  private final SimpleFormatter formatter;

  CapturedLogs() {
    this(List.of());
  }

  private CapturedLogs(final List<LogRecord> logs) {
    this.logs = new ArrayList<>(logs);
    formatter = new SimpleFormatter();
  }

  /** Removes all captured records. */
  public void clear() {
    logs.clear();
  }

  /** {@inheritDoc} */
  @Override
  public void close() {}

  /**
   * Checks whether a record at the given level has a formatted message matching part of the
   * pattern.
   *
   * @param level log level to match
   * @param pattern pattern to find
   * @return whether a matching record exists
   */
  public boolean contains(final Level level, final Pattern pattern) {
    for (final LogRecord logRecord : logs) {
      if (logRecord.getLevel().equals(level) && pattern.matcher(formatMessage(logRecord)).find()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether a record at the given level has a formatted message containing the text.
   *
   * @param level log level to match
   * @param message text to find
   * @return whether a matching record exists
   */
  public boolean contains(final Level level, final String message) {
    for (final LogRecord logRecord : logs) {
      if (logRecord.getLevel().equals(level) && formatMessage(logRecord).contains(message)) {
        return true;
      }
    }
    return false;
  }

  /** {@inheritDoc} */
  @Override
  public void flush() {}

  /**
   * Returns a copy containing records from the logger for the given class.
   *
   * @param loggerClass class whose logger records are selected
   * @return a filtered copy of these captured logs
   */
  public CapturedLogs forLogger(final Class<?> loggerClass) {
    return forLogger(Objects.requireNonNull(loggerClass, "No logger class provided").getName());
  }

  /**
   * Returns a copy containing records from the named logger.
   *
   * @param loggerName name of the logger whose records are selected
   * @return a filtered copy of these captured logs
   */
  public CapturedLogs forLogger(final String loggerName) {
    final String name = Objects.requireNonNull(loggerName, "No logger name provided");
    return new CapturedLogs(
        logs.stream().filter(logRecord -> name.equals(logRecord.getLoggerName())).toList());
  }

  /** {@inheritDoc} */
  @Override
  public Iterator<LogRecord> iterator() {
    return logs.iterator();
  }

  /**
   * Returns the formatted messages in logging order.
   *
   * @return formatted messages, with null messages represented as empty strings
   */
  public List<String> messages() {
    return logs.stream().map(this::formatMessage).toList();
  }

  /**
   * Returns the formatted messages at the given level in logging order.
   *
   * @param level log level to select
   * @return formatted messages, with null messages represented as empty strings
   */
  public List<String> messages(final Level level) {
    return logs.stream()
        .filter(logRecord -> logRecord.getLevel().equals(level))
        .map(this::formatMessage)
        .toList();
  }

  /** {@inheritDoc} */
  @Override
  public void publish(final LogRecord record) {
    final String loggerName = record.getLoggerName();
    if (record.getLevel().intValue() >= Level.CONFIG.intValue()
        && loggerName != null
        && (loggerName.startsWith("schemacrawler.") || loggerName.startsWith("us.fatehi."))) {
      logs.add(record);
    }
  }

  private String formatMessage(final LogRecord logRecord) {
    final String message = formatter.formatMessage(logRecord);
    return message == null ? "" : message;
  }
}

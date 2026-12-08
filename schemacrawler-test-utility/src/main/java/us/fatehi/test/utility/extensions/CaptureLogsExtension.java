/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.test.utility.extensions;

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Parameter;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

final class CaptureLogsExtension
    implements ParameterResolver, BeforeEachCallback, AfterEachCallback {

  private static final class LoggerSnapshot {

    private static LoggerSnapshot capture() {
      final LogManager logManager = LogManager.getLogManager();
      final Map<Logger, LoggerState> states = new IdentityHashMap<>();
      for (final String loggerName : Collections.list(logManager.getLoggerNames())) {
        final Logger logger = logManager.getLogger(loggerName);
        if (logger != null) {
          states.put(logger, new LoggerState(logger));
        }
      }

      final Logger rootLogger = Logger.getLogger("");
      states.putIfAbsent(rootLogger, new LoggerState(rootLogger));
      return new LoggerSnapshot(states);
    }

    private final Map<Logger, LoggerState> states;

    private LoggerSnapshot(final Map<Logger, LoggerState> states) {
      this.states = states;
    }

    private void configureForCapture(final CapturedLogs logs) {
      final Logger rootLogger = Logger.getLogger("");
      for (final Logger logger : states.keySet()) {
        removeHandlers(logger);
        if (logger == rootLogger) {
          logger.setLevel(MAXIMUM_LEVEL);
          logger.addHandler(logs);
        } else {
          logger.setUseParentHandlers(true);
          logger.setLevel(isApplicationLogger(logger) ? MAXIMUM_LEVEL : Level.OFF);
        }
      }
    }

    private void restore() {
      final LogManager logManager = LogManager.getLogManager();
      for (final String loggerName : Collections.list(logManager.getLoggerNames())) {
        final Logger logger = logManager.getLogger(loggerName);
        if (logger == null) {
          continue;
        }
        final LoggerState state = states.get(logger);
        if (state == null) {
          reset(logger);
        } else {
          state.restore();
        }
      }

      for (final LoggerState state : states.values()) {
        state.restore();
      }
    }
  }

  private static final class LoggerState {

    private final Logger logger;
    private final Level level;
    private final List<Handler> handlers;
    private final boolean useParentHandlers;

    private LoggerState(final Logger logger) {
      this.logger = logger;
      level = logger.getLevel();
      handlers = List.of(logger.getHandlers());
      useParentHandlers = logger.getUseParentHandlers();
    }

    private void restore() {
      removeHandlers(logger);
      logger.setLevel(level);
      logger.setUseParentHandlers(useParentHandlers);
      for (final Handler handler : handlers) {
        logger.addHandler(handler);
      }
    }
  }

  private static final Level MAXIMUM_LEVEL = Level.CONFIG;
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(CaptureLogsExtension.class);

  private static final String LOGS_KEY = "captured-logs";

  private static final String SNAPSHOT_KEY = "logger-snapshot";

  private static boolean isApplicationLogger(final Logger logger) {
    final String loggerName = logger.getName();
    return loggerName.startsWith("schemacrawler.") || loggerName.startsWith("us.fatehi.");
  }

  private static void removeHandlers(final Logger logger) {
    for (final Handler handler : logger.getHandlers()) {
      logger.removeHandler(handler);
    }
  }

  private static void reset(final Logger logger) {
    removeHandlers(logger);
    logger.setLevel(null);
    logger.setUseParentHandlers(true);
  }

  @Override
  public void afterEach(final ExtensionContext context) throws Exception {
    final ExtensionContext.Store store = context.getStore(NAMESPACE);
    final CapturedLogs logs = store.remove(LOGS_KEY, CapturedLogs.class);
    if (logs != null) {
      logs.close();
    }
    final LoggerSnapshot snapshot = store.remove(SNAPSHOT_KEY, LoggerSnapshot.class);
    if (snapshot != null) {
      snapshot.restore();
    }
  }

  @Override
  public void beforeEach(final ExtensionContext context) throws Exception {
    final CapturedLogs logs = new CapturedLogs();
    final LoggerSnapshot snapshot = LoggerSnapshot.capture();
    final ExtensionContext.Store store = context.getStore(NAMESPACE);
    store.put(LOGS_KEY, logs);
    store.put(SNAPSHOT_KEY, snapshot);
    snapshot.configureForCapture(logs);
  }

  @Override
  public Object resolveParameter(
      final ParameterContext parameterContext, final ExtensionContext extensionContext)
      throws ParameterResolutionException {
    return requireNonNull(
        extensionContext.getStore(NAMESPACE).get(LOGS_KEY, CapturedLogs.class),
        "No captured logs available");
  }

  @Override
  public boolean supportsParameter(
      final ParameterContext parameterContext, final ExtensionContext extensionContext)
      throws ParameterResolutionException {
    final Parameter parameter = parameterContext.getParameter();
    return parameter.getType().equals(CapturedLogs.class);
  }
}

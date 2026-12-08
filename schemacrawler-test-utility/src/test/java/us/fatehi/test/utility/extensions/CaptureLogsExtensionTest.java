/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.test.utility.extensions;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtensionContext;

@CaptureLogs
@TestMethodOrder(OrderAnnotation.class)
public class CaptureLogsExtensionTest {

  private static final String LATE_LOGGER_NAME =
      "schemacrawler.test.utility.extensions.CaptureLogsExtensionTest.late";
  private static final Logger EXISTING_LOGGER =
      Logger.getLogger("schemacrawler.test.utility.extensions.CaptureLogsExtensionTest.existing");
  private static final Logger ROOT_LOGGER = Logger.getLogger("");
  private static final Handler EXISTING_TEST_HANDLER = new TestHandler();
  private static final Handler ROOT_TEST_HANDLER = new TestHandler();

  private static LoggerState originalExistingLoggerState;
  private static LoggerState originalRootLoggerState;
  private static CapturedLogs earlierLogs;
  private static Logger lateLogger;

  @AfterAll
  public static void restoreLoggerConfiguration() {
    try {
      assertThat(EXISTING_LOGGER.getLevel(), is(Level.FINE));
      assertThat(EXISTING_LOGGER.getHandlers(), arrayContaining(EXISTING_TEST_HANDLER));
      assertThat(EXISTING_LOGGER.getUseParentHandlers(), is(false));
      assertThat(ROOT_LOGGER.getLevel(), is(Level.WARNING));
      assertThat(ROOT_LOGGER.getHandlers(), arrayContaining(ROOT_TEST_HANDLER));
      assertThat(ROOT_LOGGER.getUseParentHandlers(), is(false));
      assertThat(lateLogger.getLevel(), is(nullValue()));
      assertThat(lateLogger.getHandlers(), arrayWithSize(0));
      assertThat(lateLogger.getUseParentHandlers(), is(true));
    } finally {
      originalExistingLoggerState.restore();
      originalRootLoggerState.restore();
    }
  }

  @BeforeAll
  public static void setKnownLoggerConfiguration() {
    originalExistingLoggerState = new LoggerState(EXISTING_LOGGER);
    originalRootLoggerState = new LoggerState(ROOT_LOGGER);

    EXISTING_LOGGER.setLevel(Level.FINE);
    EXISTING_LOGGER.setUseParentHandlers(false);
    removeHandlers(EXISTING_LOGGER);
    EXISTING_LOGGER.addHandler(EXISTING_TEST_HANDLER);

    ROOT_LOGGER.setLevel(Level.WARNING);
    ROOT_LOGGER.setUseParentHandlers(false);
    removeHandlers(ROOT_LOGGER);
    ROOT_LOGGER.addHandler(ROOT_TEST_HANDLER);
  }

  @Test
  @Order(1)
  public void capturesLoggerCreatedDuringTest(final CapturedLogs logs) {
    lateLogger = Logger.getLogger(LATE_LOGGER_NAME);
    lateLogger.info("created after capture started");
    earlierLogs = logs;

    assertThat(logs.contains(Level.INFO, "created after capture started"), is(true));
  }

  @Test
  @Order(2)
  public void laterRecordsDoNotReachEarlierCapturedLogs(final CapturedLogs logs) {
    lateLogger.info("record from later test");

    assertThat(logs.contains(Level.INFO, "record from later test"), is(true));
    assertThat(earlierLogs.contains(Level.INFO, "record from later test"), is(false));
  }

  @Test
  @Order(3)
  public void excludesNonApplicationLoggerRecords(final CapturedLogs logs) {
    final Logger thirdPartyLogger = Logger.getLogger("org.example.thirdparty.Logger");
    thirdPartyLogger.warning("third-party record");

    assertThat(logs.contains(Level.WARNING, "third-party record"), is(false));
  }

  @Test
  @Order(4)
  public void afterEachToleratesMissingSnapshot() throws Exception {
    final CaptureLogsExtension extension = new CaptureLogsExtension();
    final ExtensionContext context = mock(ExtensionContext.class);
    final ExtensionContext.Store store = mock(ExtensionContext.Store.class);
    when(context.getStore(any(ExtensionContext.Namespace.class))).thenReturn(store);

    extension.afterEach(context);
  }

  private static void removeHandlers(final Logger logger) {
    for (final Handler handler : logger.getHandlers()) {
      logger.removeHandler(handler);
    }
  }

  private static final class LoggerState {

    private final Logger logger;
    private final Level level;
    private final Handler[] handlers;
    private final boolean useParentHandlers;

    private LoggerState(final Logger logger) {
      this.logger = logger;
      level = logger.getLevel();
      handlers = logger.getHandlers();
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

  private static final class TestHandler extends Handler {

    @Override
    public void close() {}

    @Override
    public void flush() {}

    @Override
    public void publish(final LogRecord record) {}
  }
}

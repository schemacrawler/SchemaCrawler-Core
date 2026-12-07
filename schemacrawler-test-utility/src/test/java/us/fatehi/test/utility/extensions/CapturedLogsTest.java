/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.test.utility.extensions;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;

import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

public class CapturedLogsTest {

  @Test
  public void containsAnchoredPattern() {
    final CapturedLogs logs = logsWithMessage("Schema vocabulary: coverage <0.25>");

    assertThat(logs.contains(Level.INFO, Pattern.compile("^coverage$")), is(false));
  }

  @Test
  public void containsNullMessage() {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord record = new LogRecord(Level.INFO, null);
    record.setLoggerName("schemacrawler.test");
    logs.publish(record);

    assertThat(logs.contains(Level.INFO, "coverage"), is(false));
    assertThat(logs.contains(Level.INFO, Pattern.compile("coverage")), is(false));
  }

  @Test
  public void containsPartialPattern() {
    final CapturedLogs logs = logsWithMessage("Schema vocabulary: coverage <0.25>");

    assertThat(logs.contains(Level.INFO, Pattern.compile("coverage <0\\.\\d+>")), is(true));
  }

  @Test
  public void containsString() {
    final CapturedLogs logs = logsWithMessage("Schema vocabulary: table coverage");

    assertThat(logs.contains(Level.INFO, "table coverage"), is(true));
  }

  @Test
  public void containsWrongLevel() {
    final CapturedLogs logs = logsWithMessage("Schema vocabulary: table coverage");

    assertThat(logs.contains(Level.WARNING, "table coverage"), is(false));
  }

  @Test
  public void messagesFormatsParameterizedRecordsAndPreservesOrder() {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord firstRecord = new LogRecord(Level.INFO, "Loaded {0} tables");
    firstRecord.setLoggerName("schemacrawler.test");
    firstRecord.setParameters(new Object[] {5});
    logs.publish(firstRecord);
    final LogRecord secondRecord = new LogRecord(Level.WARNING, "Skipped one table");
    secondRecord.setLoggerName("schemacrawler.test");
    logs.publish(secondRecord);

    assertThat(logs.messages(), contains("Loaded 5 tables", "Skipped one table"));
    assertThat(logs.messages(Level.INFO), contains("Loaded 5 tables"));
    assertThat(logs.messages(Level.WARNING), contains("Skipped one table"));
  }

  @Test
  public void messagesTreatsNullMessageAsEmptyText() {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord record = new LogRecord(Level.INFO, null);
    record.setLoggerName("schemacrawler.test");
    logs.publish(record);

    assertThat(logs.messages(), contains(""));
    assertThat(logs.messages(Level.INFO), contains(""));
  }

  @Test
  public void forLoggerReturnsFilteredViews() {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord classRecord = new LogRecord(Level.INFO, "class message");
    classRecord.setLoggerName(CapturedLogsTest.class.getName());
    logs.publish(classRecord);
    final LogRecord namedRecord = new LogRecord(Level.INFO, "named message");
    namedRecord.setLoggerName("schemacrawler.other.Logger");
    logs.publish(namedRecord);

    assertThat(logs.forLogger(CapturedLogsTest.class).messages(), contains("class message"));
    assertThat(logs.forLogger("schemacrawler.other.Logger").messages(), contains("named message"));
    assertThat(logs.messages(), contains("class message", "named message"));
  }

  @Test
  public void publishFiltersNonApplicationAndFineRecords() {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord thirdPartyRecord = new LogRecord(Level.INFO, "third-party message");
    thirdPartyRecord.setLoggerName("org.example.Library");
    logs.publish(thirdPartyRecord);
    final LogRecord fineRecord = new LogRecord(Level.FINE, "fine message");
    fineRecord.setLoggerName("schemacrawler.test");
    logs.publish(fineRecord);

    assertThat(logs.messages(), is(empty()));
  }

  private CapturedLogs logsWithMessage(final String message) {
    final CapturedLogs logs = new CapturedLogs();
    final LogRecord record = new LogRecord(Level.INFO, message);
    record.setLoggerName("schemacrawler.test");
    logs.publish(record);
    return logs;
  }
}

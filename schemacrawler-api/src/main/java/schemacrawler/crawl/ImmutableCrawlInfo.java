/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static java.lang.System.lineSeparator;
import static java.time.ZoneOffset.UTC;
import static java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME;
import static java.time.temporal.ChronoField.DAY_OF_MONTH;
import static java.time.temporal.ChronoField.HOUR_OF_DAY;
import static java.time.temporal.ChronoField.MINUTE_OF_HOUR;
import static java.time.temporal.ChronoField.MONTH_OF_YEAR;
import static java.time.temporal.ChronoField.SECOND_OF_MINUTE;
import static java.time.temporal.ChronoField.YEAR;
import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.Serial;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.SignStyle;
import java.util.UUID;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schemacrawler.Version;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.property.BaseProductVersion;
import us.fatehi.utility.property.JvmSystemInfo;
import us.fatehi.utility.property.OperatingSystemInfo;
import us.fatehi.utility.property.ProductVersion;

/** SchemaCrawler crawl information. */
final class ImmutableCrawlInfo implements CrawlInfo {

  @Serial private static final long serialVersionUID = 5982990326485881993L;

  public static final DateTimeFormatter DATE_TIME_FORMATTER =
      new DateTimeFormatterBuilder()
          .appendValue(YEAR, 4, 10, SignStyle.EXCEEDS_PAD)
          .appendLiteral('-')
          .appendValue(MONTH_OF_YEAR, 2)
          .appendLiteral('-')
          .appendValue(DAY_OF_MONTH, 2)
          .appendLiteral(' ')
          .appendValue(HOUR_OF_DAY, 2)
          .appendLiteral(':')
          .appendValue(MINUTE_OF_HOUR, 2)
          .appendLiteral(':')
          .appendValue(SECOND_OF_MINUTE, 2)
          .toFormatter();

  private final UUID runId;
  private final Instant crawlTimestamp;
  private final String title;
  private final ProductVersion jvmVersion;
  private final ProductVersion operatingSystemVersion;
  private final ProductVersion schemaCrawlerVersion;
  private final ProductVersion databaseVersion;
  private final ProductVersion jdbcDriverVersion;
  private final DatabaseServerFingerprint databaseServerFingerprint;

  ImmutableCrawlInfo(
      final String title, final ProductVersion databaseInfo, final ProductVersion jdbcDriverInfo) {
    this(title, databaseInfo, jdbcDriverInfo, null);
  }

  ImmutableCrawlInfo(
      final String title,
      final ProductVersion databaseInfo,
      final ProductVersion jdbcDriverInfo,
      final DatabaseServerFingerprint databaseServerFingerprint) {
    requireNonNull(databaseInfo, "No database information provided");
    requireNonNull(jdbcDriverInfo, "No JDBC driver information provided");
    this.title = trimToEmpty(title);
    this.databaseServerFingerprint = databaseServerFingerprint;

    schemaCrawlerVersion = Version.version();
    operatingSystemVersion = OperatingSystemInfo.operatingSystemInfo();
    jvmVersion = JvmSystemInfo.jvmSystemInfo();

    databaseVersion = new BaseProductVersion(databaseInfo);
    jdbcDriverVersion = new BaseProductVersion(jdbcDriverInfo);

    crawlTimestamp = Instant.now();
    runId = UUID.randomUUID();
  }

  @Override
  public String getCrawlTimestamp() {
    final ZonedDateTime dateTime = getCrawlTimestampUTC();
    return DATE_TIME_FORMATTER.format(dateTime);
  }

  @Override
  public Instant getCrawlTimestampInstant() {
    return crawlTimestamp;
  }

  @Override
  public DatabaseServerFingerprint getDatabaseServerFingerprint() {
    if (databaseServerFingerprint != null) {
      return databaseServerFingerprint;
    }
    return new DatabaseServerFingerprint();
  }

  /** {@inheritDoc} */
  @Override
  public ProductVersion getDatabaseVersion() {
    return databaseVersion;
  }

  /** {@inheritDoc} */
  @Override
  public ProductVersion getJdbcDriverVersion() {
    return jdbcDriverVersion;
  }

  /** {@inheritDoc} */
  @Override
  public ProductVersion getJvmVersion() {
    return jvmVersion;
  }

  /** {@inheritDoc} */
  @Override
  public ProductVersion getOperatingSystemVersion() {
    return operatingSystemVersion;
  }

  /** {@inheritDoc} */
  @Override
  public String getRunId() {
    return runId.toString();
  }

  /** {@inheritDoc} */
  @Override
  public ProductVersion getSchemaCrawlerVersion() {
    return schemaCrawlerVersion;
  }

  @Override
  public String getTitle() {
    return title;
  }

  /** {@inheritDoc} */
  @Override
  public String toString() {
    return toHeader("--");
  }

  /** {@inheritDoc} */
  @Override
  public String toHeader(final String commentMarker) {
    final String marker = commentMarker == null ? "" : commentMarker;
    final String crawlTimestampString = ISO_LOCAL_DATE_TIME.format(getCrawlTimestampUTC());

    final StringBuilder info = new StringBuilder(1024);
    info.append(marker).append(" generated by: ").append(schemaCrawlerVersion);
    info.append(lineSeparator());
    info.append(marker).append(" generated on: ").append(crawlTimestampString);
    info.append(lineSeparator());
    info.append(marker).append(" database: ").append(databaseVersion).append(lineSeparator());
    info.append(marker).append(" driver: ").append(jdbcDriverVersion).append(lineSeparator());
    info.append(marker).append(" operating system: ").append(operatingSystemVersion);
    info.append(lineSeparator());
    info.append(marker).append(" JVM system: ").append(jvmVersion).append(lineSeparator());
    return info.toString();
  }

  private ZonedDateTime getCrawlTimestampUTC() {
    return ZonedDateTime.ofInstant(crawlTimestamp, UTC);
  }
}

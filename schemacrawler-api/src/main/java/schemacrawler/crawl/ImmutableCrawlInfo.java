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
import static us.fatehi.utility.Utility.replaceUnprintable;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.Serial;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.SignStyle;
import java.util.UUID;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schema.Identifiers;
import schemacrawler.schemacrawler.Version;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.property.BaseProductVersion;
import us.fatehi.utility.property.JvmSystemInfo;
import us.fatehi.utility.property.OperatingSystemInfo;
import us.fatehi.utility.property.ProductVersion;

/** SchemaCrawler crawl information. */
final class ImmutableCrawlInfo implements CrawlInfo {

  @Serial private static final long serialVersionUID = -2406385146023817421L;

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

  private static void appendLine(
      final StringBuilder info, final String marker, final String label, final Object value) {
    if (!marker.isEmpty()) {
      info.append(marker).append(" ");
    }
    info.append(label).append(": ").append(value).append(lineSeparator());
  }

  private static void appendYaml(
      final StringBuilder yaml, final int level, final String key, final String value) {
    yaml.append("  ".repeat(level))
        .append(key)
        .append(": ")
        .append(quote(value))
        .append(lineSeparator());
  }

  private static String quote(final String value) {
    final StringBuilder quoted = new StringBuilder("\"");
    for (final char c : String.valueOf(value).toCharArray()) {
      switch (c) {
        case '\\' -> quoted.append("\\\\");
        case '"' -> quoted.append("\\\"");
        case '\n' -> quoted.append("\\n");
        case '\r' -> quoted.append("\\r");
        case '\t' -> quoted.append("\\t");
        default -> {
          if (c < 0x20 || c == 0x7f) {
            quoted.append(String.format("\\u%04x", (int) c));
          } else {
            quoted.append(c);
          }
        }
      }
    }
    return quoted.append('"').toString();
  }

  private final UUID runId;
  private final Instant crawlTimestamp;
  private final String title;
  private final ProductVersion jvmVersion;
  private final ProductVersion operatingSystemVersion;
  private final ProductVersion schemaCrawlerVersion;
  private final ProductVersion databaseVersion;
  private final ProductVersion jdbcDriverVersion;
  private final DatabaseServerFingerprint databaseServerFingerprint;
  private final Identifiers identifiers;

  ImmutableCrawlInfo(
      final String title,
      final ProductVersion databaseInfo,
      final ProductVersion jdbcDriverInfo,
      final Identifiers identifiers) {
    this(title, databaseInfo, jdbcDriverInfo, identifiers, null);
  }

  ImmutableCrawlInfo(
      final String title,
      final ProductVersion databaseInfo,
      final ProductVersion jdbcDriverInfo,
      final Identifiers identifiers,
      final DatabaseServerFingerprint databaseServerFingerprint) {
    requireNonNull(databaseInfo, "No database information provided");
    requireNonNull(jdbcDriverInfo, "No JDBC driver information provided");
    this.identifiers = requireNonNull(identifiers, "No identifiers provided");
    this.title = trimToEmpty(replaceUnprintable(title, ""));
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

  @Override
  public Identifiers identifiers() {
    return identifiers;
  }

  /** {@inheritDoc} */
  @Override
  public String toHeader(final String commentMarker) {
    final String marker = trimToEmpty(commentMarker);
    final String crawlTimestampString = ISO_LOCAL_DATE_TIME.format(getCrawlTimestampUTC());

    final StringBuilder info = new StringBuilder(1024);
    if (!title.isEmpty()) {
      appendLine(info, marker, "title", title);
    }
    appendLine(info, marker, "generated by", schemaCrawlerVersion);
    appendLine(info, marker, "generated on", crawlTimestampString);
    appendLine(info, marker, "database", databaseVersion);
    appendLine(info, marker, "driver", jdbcDriverVersion);
    return info.toString();
  }

  /** {@inheritDoc} */
  @Override
  public String toString() {
    // This text is for logs and diagnostics; no code parses it.
    final StringBuilder yaml = new StringBuilder(1024);
    yaml.append("crawl-info:").append(lineSeparator());
    appendYaml(yaml, 1, "runId", runId.toString());
    appendYaml(yaml, 1, "title", title);
    appendYaml(yaml, 1, "crawlTimestamp", ISO_LOCAL_DATE_TIME.format(getCrawlTimestampUTC()));
    appendYaml(yaml, 1, "schemaCrawlerVersion", String.valueOf(schemaCrawlerVersion));
    appendYaml(yaml, 1, "databaseVersion", String.valueOf(databaseVersion));
    appendYaml(yaml, 1, "jdbcDriverVersion", String.valueOf(jdbcDriverVersion));
    appendYaml(yaml, 1, "operatingSystemVersion", String.valueOf(operatingSystemVersion));
    appendYaml(yaml, 1, "jvmVersion", String.valueOf(jvmVersion));

    final DatabaseServerFingerprint fingerprint = getDatabaseServerFingerprint();
    yaml.append("  databaseServerFingerprint:").append(lineSeparator());
    appendYaml(yaml, 2, "databaseSystemIdentifier", fingerprint.databaseSystemIdentifier());
    appendYaml(yaml, 2, "hostClassification", String.valueOf(fingerprint.hostClassification()));
    appendYaml(yaml, 2, "fingerprint", fingerprint.fingerprint());
    appendYaml(yaml, 2, "confidence", String.valueOf(fingerprint.confidence()));
    return yaml.toString();
  }

  private ZonedDateTime getCrawlTimestampUTC() {
    return ZonedDateTime.ofInstant(crawlTimestamp, UTC);
  }
}

package schemacrawler.test.utility.crawl;

import static java.time.ZoneOffset.UTC;
import static java.time.temporal.ChronoField.DAY_OF_MONTH;
import static java.time.temporal.ChronoField.HOUR_OF_DAY;
import static java.time.temporal.ChronoField.MINUTE_OF_HOUR;
import static java.time.temporal.ChronoField.MONTH_OF_YEAR;
import static java.time.temporal.ChronoField.SECOND_OF_MINUTE;
import static java.time.temporal.ChronoField.YEAR;
import static us.fatehi.utility.Utility.trimToEmpty;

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
import us.fatehi.utility.property.ProductVersion;

public class LightCrawlInfo implements CrawlInfo {

  /** */
  private static final long serialVersionUID = -5364676721666592503L;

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
  private final ProductVersion jvmVersion;
  private final String title;
  private final ProductVersion operatingSystemVersion;
  private final ProductVersion schemaCrawlerVersion;
  private final ProductVersion databaseVersion;
  private final ProductVersion jdbcDriverVersion;

  public LightCrawlInfo() {
    this("");
  }

  public LightCrawlInfo(final String title) {
    this.title = trimToEmpty(title);

    schemaCrawlerVersion = Version.version();
    operatingSystemVersion = new BaseProductVersion("OS", "0.0");
    jvmVersion = new BaseProductVersion("JDK", "0.0");

    databaseVersion = new BaseProductVersion("TestDB", "v1.0");
    jdbcDriverVersion = new BaseProductVersion("TestDB JDBC Driver", "v1.0");

    crawlTimestamp = Instant.EPOCH;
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
    return Identifiers.STANDARD;
  }

  /** {@inheritDoc} */
  @Override
  public String toHeader(final String commentMarker) {
    return "";
  }

  /** {@inheritDoc} */
  @Override
  public String toString() {
    return "";
  }

  private ZonedDateTime getCrawlTimestampUTC() {
    return ZonedDateTime.ofInstant(crawlTimestamp, UTC);
  }
}

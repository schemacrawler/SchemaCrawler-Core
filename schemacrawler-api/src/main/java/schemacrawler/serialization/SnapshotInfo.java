/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Optional;
import java.util.Properties;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.CrawlInfo;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.jdbc.serverfingerprint.FingerprintConfidence;
import us.fatehi.utility.property.ProductVersion;

/**
 * Describes a snapshot. It is for display only, since it is not covered by the checksum, and never
 * has the connection URL, host or user name.
 */
public record SnapshotInfo(
    String title,
    Instant crawlTimestamp,
    String schemaCrawlerVersion,
    String databaseProduct,
    String databaseVersion,
    String serverFingerprint,
    int schemaCount,
    int tableCount,
    int routineCount) {

  private static final int FORMAT_VERSION = 1;
  private static final int MAX_TEXT_LENGTH = 100;

  static SnapshotInfo of(final Catalog catalog) {
    final CrawlInfo crawlInfo = catalog.getCrawlInfo();
    final ProductVersion database = crawlInfo.getDatabaseVersion();
    return new SnapshotInfo(
        trimToEmpty(crawlInfo.getTitle()),
        crawlInfo.getCrawlTimestampInstant(),
        crawlInfo.getSchemaCrawlerVersion().getProductVersion(),
        database.getProductName(),
        database.getProductVersion(),
        serverFingerprint(crawlInfo.getDatabaseServerFingerprint()),
        catalog.getSchemas().size(),
        catalog.getTables().size(),
        catalog.getRoutines().size());
  }

  /** Nothing is returned if the text is missing, damaged or in a format that is not known. */
  static Optional<SnapshotInfo> parse(final String header) {
    if (isBlank(header)) {
      return Optional.empty();
    }
    try {
      final Properties properties = new Properties();
      properties.load(new StringReader(header));
      if (number(properties, "format") != FORMAT_VERSION) {
        return Optional.empty();
      }
      return Optional.of(
          new SnapshotInfo(
              properties.getProperty("title", ""),
              Instant.parse(properties.getProperty("crawled", "")),
              properties.getProperty("schemacrawler", ""),
              properties.getProperty("database", ""),
              properties.getProperty("database-version", ""),
              properties.getProperty("server-fingerprint", ""),
              number(properties, "schemas"),
              number(properties, "tables"),
              number(properties, "routines")));
    } catch (final IOException | RuntimeException e) {
      return Optional.empty();
    }
  }

  private static int number(final Properties properties, final String key) {
    return Integer.parseInt(properties.getProperty(key, "0"));
  }

  /** Only a fingerprint with high confidence identifies one server. Others are left out. */
  private static String serverFingerprint(final DatabaseServerFingerprint fingerprint) {
    if (fingerprint == null || fingerprint.confidence() != FingerprintConfidence.HIGH) {
      return "";
    }
    return fingerprint.fingerprint();
  }

  private static void set(final Properties properties, final String key, final Object value) {
    final String text = String.valueOf(value);
    final int length = Math.min(text.codePointCount(0, text.length()), MAX_TEXT_LENGTH);
    if (!isBlank(key) && !isBlank(text)) {
      properties.setProperty(key, text.substring(0, text.offsetByCodePoints(0, length)));
    }
  }

  String toHeader() {
    final Properties properties = new Properties();
    set(properties, "format", FORMAT_VERSION);
    set(properties, "schemacrawler", schemaCrawlerVersion);
    if (!title.isBlank()) {
      set(properties, "title", title);
    }
    set(properties, "crawled", crawlTimestamp);
    set(properties, "database", databaseProduct);
    set(properties, "database-version", databaseVersion);
    if (!serverFingerprint.isBlank()) {
      set(properties, "server-fingerprint", serverFingerprint);
    }
    set(properties, "schemas", schemaCount);
    set(properties, "tables", tableCount);
    set(properties, "routines", routineCount);

    final StringWriter writer = new StringWriter();
    try {
      properties.store(writer, null);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    // Leave out the date comment, so that saving again gives the same header
    return writer.toString().replaceFirst("^#.*\\R", "");
  }
}

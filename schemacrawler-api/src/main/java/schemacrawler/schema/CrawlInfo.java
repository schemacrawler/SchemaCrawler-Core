/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schema;

import java.io.Serializable;
import java.time.Instant;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.property.ProductVersion;

public interface CrawlInfo extends Serializable {

  /**
   * Gets the timestamp of when the database was crawled, in UTC to the second.
   *
   * @return Timestamp
   */
  String getCrawlTimestamp();

  /**
   * Gets the timestamp of when the database was crawled.
   *
   * @return Timestamp
   */
  Instant getCrawlTimestampInstant();

  /**
   * Gets the database server fingerprint.
   *
   * @return Database server fingerprint
   */
  DatabaseServerFingerprint getDatabaseServerFingerprint();

  /**
   * Gets the version of the RDBMS vendor and product.
   *
   * @return Name and version of the RDBMS vendor and product
   */
  ProductVersion getDatabaseVersion();

  /**
   * Gets the name and version of the JDBC driver.
   *
   * @return Driver name and version
   */
  ProductVersion getJdbcDriverVersion();

  /**
   * Get JVM system information.
   *
   * @return JVM system information
   */
  ProductVersion getJvmVersion();

  /**
   * Get operating system information.
   *
   * @return Operating system information
   */
  ProductVersion getOperatingSystemVersion();

  /**
   * Unique identifier for each SchemaCrawler run.
   *
   * @return Unique identifier
   */
  String getRunId();

  /**
   * Gets the SchemaCrawler version.
   *
   * @return SchemaCrawler version
   */
  ProductVersion getSchemaCrawlerVersion();

  /**
   * Gets the crawl title.
   *
   * @return Crawl title
   */
  String getTitle();

  /**
   * Gets the identifier rules of the database that was crawled, so that names can be quoted the
   * same way without a database connection. It is not named as a property, so that it is not
   * written to JSON or YAML output.
   *
   * @return Identifier rules
   */
  Identifiers identifiers();

  /**
   * Gets the standard SchemaCrawler header as a block of six comment lines, each made of the
   * comment marker, one space and a label with its value. The header carries the SchemaCrawler
   * version, the crawl time in UTC, and the database, driver, operating system and JVM versions.
   *
   * @param commentMarker Marker that starts a comment line, without a trailing space, such as
   *     {@code --}, {@code #} or {@code //}
   * @return Header text, with each line ended by the line separator
   */
  String toHeader(String commentMarker);
}

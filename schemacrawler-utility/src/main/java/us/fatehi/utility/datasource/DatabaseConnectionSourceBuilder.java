/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.datasource;

import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.requireNotBlank;

import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import us.fatehi.utility.Builder;
import us.fatehi.utility.TemplatingUtility;

public class DatabaseConnectionSourceBuilder implements Builder<DatabaseConnectionSource> {

  private static Predicate<Integer> validPort = port -> port >= 1024 && port <= 65535;

  /**
   * Builds a database connection based on a JDBC connection template provided by a database
   * connector. It has subsitutable variables.
   *
   * @param connectionUrlTemplate URL template
   * @return Builder
   */
  public static DatabaseConnectionSourceBuilder builder(final String connectionUrlTemplate) {
    // NOTE: No check is done for a blank template. This exception is handled
    // downstream,
    // and a database exception is thrown instead of a generic exception.
    return new DatabaseConnectionSourceBuilder(connectionUrlTemplate);
  }

  private final String connectionUrlTemplate;
  private String defaultDatabase;
  private String defaultHost;
  private int defaultPort;
  private Map<String, String> defaultUrlx;
  private UserCredentials userCredentials;
  private Consumer<Connection> connectionInitializer;
  private String providedDatabase;
  private String providedHost;
  private Integer providedPort;
  private Map<String, String> providedUrlx;
  private Set<String> additionalDriverProperties;

  private DatabaseConnectionSourceBuilder(final String connectionUrlTemplate) {
    this.connectionUrlTemplate = connectionUrlTemplate;
    defaultHost = "localhost";
    defaultDatabase = "";
    userCredentials = new MultiUseUserCredentials();
    connectionInitializer = connection -> {};
    additionalDriverProperties = Set.of();
  }

  @Override
  public DatabaseConnectionSource build() {
    final String connectionUrl = toConnectionUrl();
    final Map<String, String> connectionUrlx = toUrlx();
    final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.newDatabaseConnectionSource(
            connectionUrl, additionalDriverProperties, connectionUrlx, userCredentials);
    connectionSource.withConnectionInitializer(connectionInitializer);
    return connectionSource;
  }

  public Consumer<Connection> getConnectionInitializer() {
    return connectionInitializer;
  }

  public String getConnectionUrlTemplate() {
    return connectionUrlTemplate;
  }

  public String toConnectionUrl() {

    requireNotBlank(connectionUrlTemplate, "No database connection URL template provided");

    final String host;
    if (isBlank(providedHost)) {
      host = defaultHost;
    } else {
      host = providedHost;
    }

    final int port;
    if (providedPort == null || providedPort < 0 || providedPort > 65535) {
      port = defaultPort;
    } else {
      port = providedPort;
    }

    final String database;
    if (isBlank(providedDatabase)) {
      database = defaultDatabase;
    } else {
      database = providedDatabase;
    }

    final Map<String, String> map = new HashMap<>();
    map.put("host", host);
    map.put("port", String.valueOf(port));
    map.put("database", database);
    // Also substitute using provided URL properties
    map.putAll(toUrlx());

    final String url = TemplatingUtility.expandTemplate(connectionUrlTemplate, map);

    return url;
  }

  public DatabaseConnectionSourceBuilder withAdditionalDriverProperties(
      final Set<String> additionalDriverProperties) {
    if (additionalDriverProperties == null) {
      this.additionalDriverProperties = Set.of();
    } else {
      this.additionalDriverProperties = additionalDriverProperties;
    }
    return this;
  }

  public DatabaseConnectionSourceBuilder withConnectionInitializer(
      final Consumer<Connection> connectionInitializer) {
    if (connectionInitializer == null) {
      this.connectionInitializer = connection -> {};
    } else {
      this.connectionInitializer = connectionInitializer;
    }
    return this;
  }

  public DatabaseConnectionSourceBuilder withDatabase(final String database) {
    providedDatabase = database;
    return this;
  }

  public DatabaseConnectionSourceBuilder withDefaultDatabase(final String defaultDatabase) {
    this.defaultDatabase = defaultDatabase;
    return this;
  }

  public DatabaseConnectionSourceBuilder withDefaultHost(final String defaultHost) {
    this.defaultHost = defaultHost;
    return this;
  }

  public DatabaseConnectionSourceBuilder withDefaultPort(final int defaultPort) {
    if (validPort.test(defaultPort)) {
      this.defaultPort = defaultPort;
    }
    return this;
  }

  public DatabaseConnectionSourceBuilder withDefaultUrlx(final Map<String, String> defaultUrlx) {
    this.defaultUrlx = defaultUrlx;
    return this;
  }

  public DatabaseConnectionSourceBuilder withDefaultUrlx(
      final String property, final boolean value) {
    return withDefaultUrlx(property, String.valueOf(value));
  }

  public DatabaseConnectionSourceBuilder withDefaultUrlx(
      final String property, final String value) {
    if (defaultUrlx == null) {
      defaultUrlx = new HashMap<>();
    }
    defaultUrlx.put(property, value);
    return this;
  }

  public DatabaseConnectionSourceBuilder withHost(final String host) {
    providedHost = host;
    return this;
  }

  public DatabaseConnectionSourceBuilder withPort(final Integer port) {
    if (port == null || !validPort.test(port)) {
      // Port is out of range
      providedPort = null;
    } else {
      providedPort = port;
    }
    return this;
  }

  public DatabaseConnectionSourceBuilder withUrlx(final Map<String, String> urlx) {
    providedUrlx = urlx;
    return this;
  }

  public DatabaseConnectionSourceBuilder withUserCredentials(
      final UserCredentials userCredentials) {
    if (userCredentials == null) {
      this.userCredentials = new MultiUseUserCredentials();
    } else {
      this.userCredentials = userCredentials;
    }
    return this;
  }

  Map<String, String> toUrlx() {
    final Map<String, String> urlx = new HashMap<>();
    if (defaultUrlx != null) {
      urlx.putAll(defaultUrlx);
    }
    if (providedUrlx != null) {
      urlx.putAll(providedUrlx);
    }
    return urlx;
  }
}

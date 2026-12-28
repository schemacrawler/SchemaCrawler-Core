/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.utility;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.schemacrawler.exceptions.InternalRuntimeException;
import schemacrawler.tools.databaseconnector.DatabaseConnector;
import schemacrawler.tools.databaseconnector.DatabaseConnectorRegistry;
import schemacrawler.tools.offline.jdbc.OfflineConnection;
import us.fatehi.utility.UtilityMarker;
import us.fatehi.utility.database.DatabaseUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseServerType;
import us.fatehi.utility.jdbc.driver.JdbcConnectionUtility;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprintBuilder;
import us.fatehi.utility.readconfig.ReadConfig;
import us.fatehi.utility.readconfig.SystemConfigBuilder;

/** SchemaCrawler utility methods. */
@UtilityMarker
public final class DatabaseConnectorUtility {

  private static final Logger LOGGER = Logger.getLogger(DatabaseConnectorUtility.class.getName());

  private static final String SC_WITHOUT_DATABASE_PLUGIN = "SC_WITHOUT_DATABASE_PLUGIN";

  private static final ReadConfig CONFIG =
      SystemConfigBuilder.builder()
          .withSystemProperties()
          .withAlias(SC_WITHOUT_DATABASE_PLUGIN, "SCHCRWLR_WITHOUT_DATABASE_PLUGIN")
          .build();

  /**
   * Checks whether a valid connection can be obtained.
   *
   * @param connectionSource Database connection source, which may be null
   * @return Whether a valid connection can be obtained
   */
  public static boolean canConnect(final DatabaseConnectionSource connectionSource) {
    if (connectionSource == null) {
      return false;
    }
    try (final Connection connection = connectionSource.get()) {
      DatabaseUtility.checkConnection(connection);
      return true;
    } catch (final Exception e) {
      LOGGER.log(Level.WARNING, "Could not obtain a database connection", e);
      return false;
    }
  }

  /**
   * Checks whether there is no live database to run queries on, either because the connection is
   * the stand-in for an offline catalog snapshot, or because no valid connection can be obtained.
   *
   * @param connectionSource Database connection source, which may be null
   * @return Whether there is no live database connection
   */
  public static boolean isOfflineConnection(final DatabaseConnectionSource connectionSource) {
    if (connectionSource == null) {
      return true;
    }
    try (final Connection connection = connectionSource.get()) {
      DatabaseUtility.checkConnection(connection);
      return connection instanceof OfflineConnection
          || connection.unwrap(Connection.class) instanceof OfflineConnection;
    } catch (final Exception e) {
      LOGGER.log(Level.WARNING, "Could not obtain a database connection", e);
      return true;
    }
  }

  /**
   * Returns database specific options using an existing SchemaCrawler database plugin.
   *
   * @return SchemaRetrievalOptions
   */
  public static SchemaRetrievalOptions matchSchemaRetrievalOptions(
      final DatabaseConnectionSource connectionSource) {
    try (final Connection connection = connectionSource.get()) {
      // Validate and open a live connection first, because plugin-specific schema
      // retrieval options may depend on database metadata from that connection.
      DatabaseUtility.checkConnection(connection);
      final DatabaseConnector dbConnector = findDatabaseConnector(connection);
      final SchemaRetrievalOptionsBuilder schemaRetrievalOptionsBuilder =
          dbConnector.getSchemaRetrievalOptionsBuilder(connection);
      final SchemaRetrievalOptions schemaRetrievalOptions = schemaRetrievalOptionsBuilder.build();
      return schemaRetrievalOptions;
    } catch (final SQLException e) {
      throw new InternalRuntimeException("Could not obtain schema retrieval options", e);
    }
  }

  /**
   * Updates the connection data source by attaching a connection initializer.
   *
   * @param connectionSource Database connection source
   * @param schemaRetrievalOptions SchemaCrawler retrieval options to convey the connection
   *     initializer from the database plugin
   */
  public static void updateConnectionDataSource(
      final DatabaseConnectionSource connectionSource,
      final SchemaRetrievalOptions schemaRetrievalOptions) {

    // Gracefully skip wiring if either side of the handoff is missing.
    if (connectionSource == null) {
      LOGGER.log(Level.CONFIG, "No database connection source provided");
      return;
    }
    if (schemaRetrievalOptions == null) {
      LOGGER.log(Level.CONFIG, "No schema retrieval options provided");
      return;
    }

    // Plugin-provided initializer must run on first connection to set
    // server-specific
    // session state before metadata crawling starts.
    connectionSource.withConnectionInitializer(schemaRetrievalOptions.getConnectionInitializer());
  }

  private static DatabaseConnector findDatabaseConnector(final Connection connection) {
    requireNonNull(connection, "No database connection provided");

    // Resolve database type from JDBC URL, then look up the matching connector.
    final String connectionUrl = JdbcConnectionUtility.getConnectionUrl(connection);
    final DatabaseServerFingerprint serverFingerprint =
        DatabaseServerFingerprintBuilder.builder(connectionUrl).build();
    final String databaseSystemIdentifier =
        normalizedIdentifier(serverFingerprint.databaseSystemIdentifier());

    final DatabaseConnectorRegistry registry = DatabaseConnectorRegistry.getRegistry();
    final DatabaseConnector dbConnector = registry.getDatabaseConnector(databaseSystemIdentifier);
    final DatabaseServerType databaseServerType = dbConnector.getDatabaseServerType();

    // Enforce plugin requirements for supported databases unless explicitly
    // bypassed.
    throwIfDatabaseConnectorRequired(databaseSystemIdentifier, databaseServerType);

    // Log SchemaCrawler database connector being used
    if (databaseServerType.isUnknownDatabaseSystem()) {
      LOGGER.log(Level.INFO, "Not using any SchemaCrawler database connector");
    } else {
      LOGGER.log(
          Level.INFO,
          "Using SchemaCrawler database connector for <%s>".formatted(databaseServerType));
    }

    return dbConnector;
  }

  private static String normalizedIdentifier(final String databaseSystemIdentifier) {
    if ("mariadb".equalsIgnoreCase(databaseSystemIdentifier)) {
      return "mysql";
    }
    if ("h2".equalsIgnoreCase(databaseSystemIdentifier)) {
      return "hsqldb";
    }
    return databaseSystemIdentifier;
  }

  private static void throwIfDatabaseConnectorRequired(
      final String databaseSystemIdentifier, final DatabaseServerType dbServerType) {
    if (isBlank(databaseSystemIdentifier) || dbServerType == null) {
      return;
    }

    final List<String> connectorsRequired =
        List.of(
            "db2",
            "h2",
            "hsqldb",
            "mariadb",
            "mysql",
            "oracle",
            "postgresql",
            "sqlite",
            "sqlserver");
    final String allowedDatabaseConnector =
        normalizedIdentifier(CONFIG.getStringValue(SC_WITHOUT_DATABASE_PLUGIN));
    final boolean isAllowed = databaseSystemIdentifier.equalsIgnoreCase(allowedDatabaseConnector);

    // Fail fast when a known database should have a plugin but none is available,
    // unless that database is explicitly allow-listed via
    // `SC_WITHOUT_DATABASE_PLUGIN`
    if (dbServerType.isUnknownDatabaseSystem()
        && connectorsRequired.contains(databaseSystemIdentifier)
        && !isAllowed) {
      throw new InternalRuntimeException(
          """
          Add the SchemaCrawler database connector plugin for <%s> to the CLASSPATH
          or set
          SC_WITHOUT_DATABASE_PLUGIN=%s
          either as an environmental variable or as a Java system property
          """
              .formatted(databaseSystemIdentifier, databaseSystemIdentifier));
    }
  }

  private DatabaseConnectorUtility() {
    // Prevent instantiation
  }
}

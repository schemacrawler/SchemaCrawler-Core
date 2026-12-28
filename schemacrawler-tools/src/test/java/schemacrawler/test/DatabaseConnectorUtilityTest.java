/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import org.junit.jupiter.api.Test;
import schemacrawler.tools.offline.jdbc.OfflineConnection;
import schemacrawler.tools.utility.DatabaseConnectorUtility;
import us.fatehi.test.utility.TestObjectUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;

public class DatabaseConnectorUtilityTest {

  @Test
  public void testCanConnectInvalid() throws Exception {
    final DatabaseConnectionSource connectionSource = mock(DatabaseConnectionSource.class);
    when(connectionSource.get()).thenThrow(new RuntimeException("Connection failed"));

    assertThat(DatabaseConnectorUtility.canConnect(connectionSource), is(false));
  }

  @Test
  public void testCanConnectNull() {
    assertThat(DatabaseConnectorUtility.canConnect(null), is(false));
  }

  @Test
  public void testCanConnectValid() throws Exception {
    final Connection connection = TestObjectUtility.mockConnection();
    final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(connection);

    assertThat(DatabaseConnectorUtility.canConnect(connectionSource), is(true));
  }

  @Test
  public void testIsOfflineCannotConnect() throws Exception {
    final DatabaseConnectionSource connectionSource = mock(DatabaseConnectionSource.class);
    when(connectionSource.get()).thenThrow(new RuntimeException("Connection failed"));

    assertThat(DatabaseConnectorUtility.isOfflineConnection(connectionSource), is(true));
  }

  @Test
  public void testIsOfflineFalse() throws Exception {
    final Connection connection = TestObjectUtility.mockConnection();
    final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(connection);
    when(connection.unwrap(Connection.class)).thenReturn(connection);

    assertThat(DatabaseConnectorUtility.isOfflineConnection(connectionSource), is(false));
  }

  @Test
  public void testIsOfflineNull() {
    assertThat(DatabaseConnectorUtility.isOfflineConnection(null), is(true));
  }

  @Test
  public void testIsOfflineTrue() throws Exception {
    final Connection connection = mock(OfflineConnection.class);
    when(connection.isValid(anyInt())).thenReturn(true);

    final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(connection);
    when(connection.unwrap(Connection.class)).thenReturn(connection);

    assertThat(DatabaseConnectorUtility.isOfflineConnection(connectionSource), is(true));
  }
}

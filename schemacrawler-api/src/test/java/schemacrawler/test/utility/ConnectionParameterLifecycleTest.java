/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

@WithTestDatabase
public class ConnectionParameterLifecycleTest {

  private static Connection classConnection;
  private static Connection previousConnection;

  @BeforeAll
  public static void keepConnection(final Connection connection) {
    classConnection = connection;
  }

  @AfterAll
  public static void forgetConnections() {
    classConnection = null;
    previousConnection = null;
  }

  @Test
  @DisplayName("A test can close its connection itself")
  public void closesConnection(final Connection connection) throws SQLException {
    connection.close();

    assertThat(connection.isClosed(), is(true));
  }

  @RepeatedTest(15)
  @DisplayName("More tests than pooled connections each get an open connection")
  public void moreTestsThanPooledConnections(final Connection connection) throws SQLException {
    assertThat(connection.isClosed(), is(false));
    assertThat(classConnection.isClosed(), is(false));
    if (previousConnection != null) {
      assertThat(previousConnection.isClosed(), is(true));
    }
    previousConnection = connection;
  }
}

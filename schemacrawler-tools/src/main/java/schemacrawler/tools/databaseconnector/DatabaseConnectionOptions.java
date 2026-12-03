/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.databaseconnector;

import us.fatehi.utility.Options;

public sealed interface DatabaseConnectionOptions extends Options
    permits DatabaseUrlConnectionOptions, DatabaseServerHostConnectionOptions {

  String databaseSystemIdentifier();
}

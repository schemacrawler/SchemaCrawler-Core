/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.database;

import static us.fatehi.utility.Utility.isBlank;

import java.util.function.Predicate;
import us.fatehi.utility.Utility;

/**
 * Tells whether a whole name is system-generated, meaning the database made up the name, or
 * reserved it for its own use, instead of the schema author choosing it. The check looks at the
 * text of the name only, so it can be used with any object, or with no object at all.
 */
public final class IgnoreSystemGeneratedNames implements Predicate<String> {

  private static final Predicate<String> SYSTEM_GENERATED_NAME_PATTERNS =
      Utility.patternsToPredicate(
          "INTEG_[0-9]+", // Firebird
          "CONSTRAINT_[A-Z0-9]+", // H2
          "SYS_(?:[FP]K|CT)_[0-9]{5}", // HSQLDB
          "RDB\\$[A-Z]*[0-9]+", // Firebird
          "SQL[0-9]{15}", // DB2
          ".+_ibfk_1", // MySQL, MariaDB
          "\\d+", // MariaDB 12.1+
          "SYS_C.+", // Oracle
          ".+_[pf]key", // PostgreSQL
          ".+_not_null", // PostgreSQL
          "(FK__[^_]+__[^_]+__[A-Z0-9]+|PK__[^_]+__[A-Z0-9]+|IDX_[^_]+_[^_]+)", // SQL Server
          "SCHCRWLR_[A-Z0-9]{8}_[A-Z0-9]{8}", // SchemaCrawler
          // Columns that the database engine adds or reserves, in any letter case
          "(?i)(rowguid|msrepl_tran_version)", // SQL Server
          "(?i)(rowid|SYS_NC.+)", // Oracle
          "(?i)(ctid|xmin|xmax|cmin|cmax|tableoid|oid)", // PostgreSQL
          "(?i)(_rowid_)", // SQLite, DB2
          "(?i)(db_row_id)"); // MySQL

  /**
   * Checks whether a whole name is system-generated.
   *
   * @param name Name of a database object, which may be null or blank
   * @return True if the name is system-generated, and false for a user-chosen, null or blank name
   */
  @Override
  public boolean test(final String name) {
    if (isBlank(name)) {
      return false;
    }
    return SYSTEM_GENERATED_NAME_PATTERNS.test(name);
  }
}

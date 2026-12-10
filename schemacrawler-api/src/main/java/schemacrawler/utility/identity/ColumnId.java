/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.child;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;

/**
 * Identifier of a column, made of the identifier of its table and its name.
 *
 * @param table Identifier of the table, never null
 * @param name Name, never blank
 */
public record ColumnId(TableId table, String name) implements ObjectId {

  /** Collection word of a column identifiers. */
  public static final String COLLECTION = "columns";

  /** Validates the table and the name. */
  public ColumnId {
    requireParent(table, "table identifier");
    requireName(name, "a column name");
  }

  @Override
  public String authority() {
    return table.authority();
  }

  @Override
  public List<String> segments() {
    return child(table, COLLECTION, name);
  }
}

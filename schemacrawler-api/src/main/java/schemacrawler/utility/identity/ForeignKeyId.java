/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static java.util.Objects.requireNonNull;
import static schemacrawler.utility.identity.IdentitySupport.child;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;

/**
 * Identifier of a foreign key, made of the identifier of its table and its name, which
 * SchemaCrawler always provides. The identifier also holds the identifiers of the columns of the
 * foreign key table that make up the foreign key, in key sequence order. The columns are not part
 * of the URI, which is the same as that of a {@link ConstraintId} with the same name, but they let
 * the identifier be adapted to other naming schemes that are based on the columns.
 *
 * @param table Identifier of the table that holds the foreign key, never null
 * @param name Name, never blank
 * @param columns Identifiers of the columns of the table, in key sequence order, never empty
 */
public record ForeignKeyId(TableId table, String name, List<ColumnId> columns) implements KeyId {

  /** Collection word of a foreign key identifiers, the same as for other constraints. */
  public static final String COLLECTION = ConstraintId.COLLECTION;

  /** Validates the table, the name and the columns, and copies the columns. */
  public ForeignKeyId {
    requireParent(table, "table identifier");
    requireName(name, "a foreign key name");
    requireNonNull(columns, "No column identifiers provided");
    columns = List.copyOf(columns);
    if (columns.isEmpty()) {
      throw new IllegalArgumentException("No column identifiers provided");
    }
    for (final ColumnId column : columns) {
      if (!table.equals(column.table())) {
        throw new IllegalArgumentException(
            "Column <%s> is not a column of the table of the foreign key".formatted(column));
      }
    }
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

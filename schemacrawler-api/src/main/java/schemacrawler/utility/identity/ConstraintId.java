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
import java.util.Set;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a constraint, made of the identifier of its table, its name and its kind. The kind
 * is the object type of the constraint, and gives the type of the identifier.
 *
 * @param table Identifier of the table, never null
 * @param name Name, never blank
 * @param kind Object type of the constraint: {@code primary_key}, {@code unique_key}, {@code
 *     check_constraint}, {@code foreign_key}, or {@code table_constraint} for any other kind
 */
public record ConstraintId(TableId table, String name, ConceptualObjectType kind) implements KeyId {

  private static final Set<ConceptualObjectType> KINDS =
      Set.of(
          ConceptualObjectType.primary_key,
          ConceptualObjectType.unique_key,
          ConceptualObjectType.check_constraint,
          ConceptualObjectType.foreign_key,
          ConceptualObjectType.table_constraint);

  /** Validates the table, the name and the kind. */
  public ConstraintId {
    requireParent(table, "table identifier");
    requireName(name, "a constraint name");
    requireParent(kind, "constraint kind");
    if (!KINDS.contains(kind)) {
      throw new IllegalArgumentException("<%s> is not the kind of a constraint".formatted(kind));
    }
  }

  @Override
  public List<String> segments() {
    return child(table, name);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(kind);
  }
}

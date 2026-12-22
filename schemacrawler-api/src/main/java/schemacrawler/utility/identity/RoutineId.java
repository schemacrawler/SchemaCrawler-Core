/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.schema.ConceptualObjectType.routine;
import static schemacrawler.utility.identity.IdentitySupport.path;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;
import static us.fatehi.utility.Utility.isBlank;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a procedure or function, made of the identifier of its schema, its name and its
 * specific name. The schema is {@link SchemaId#NO_SCHEMA} for an object that has neither a catalog
 * nor a schema. The specific name ends the path, and tells overloaded routines apart. It is {@code
 * _} in the path when it is blank or equal to the name, so that the identifier of a routine that
 * has no overloads is the same in every database.
 *
 * @param schema Identifier of the schema, never null
 * @param name Name, never blank
 * @param specificName Specific name, or null when it is blank or the same as the name
 */
public record RoutineId(SchemaId schema, String name, String specificName) implements ObjectId {

  /** Validates the schema and the name, and drops a specific name that adds nothing. */
  public RoutineId {
    requireParent(schema, "schema identifier");
    requireName(name, "a procedure or function name");
    if (isBlank(specificName) || name.equals(specificName)) {
      specificName = null;
    }
  }

  @Override
  public List<String> segments() {
    return path(schema, name, specificName);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(routine);
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.joinParts;
import static schemacrawler.utility.identity.IdentitySupport.requireName;

import java.util.List;

/**
 * Identifier of a procedure or function, made of the identifier of its schema and its name. The
 * schema may be null for an object that has neither a catalog nor a schema.
 *
 * @param schema Identifier of the schema, may be null
 * @param name Name, never blank
 */
public record RoutineId(SchemaId schema, String name) implements ObjectId {

  /** Authority of a procedure or function identifiers. */
  public static final String AUTHORITY = "routines";

  /** Validates the name. */
  public RoutineId {
    requireName(name, "a procedure or function name");
  }

  @Override
  public String authority() {
    return AUTHORITY;
  }

  @Override
  public List<String> segments() {
    return List.of(joinParts(schema == null ? null : schema.fullName(), name));
  }
}

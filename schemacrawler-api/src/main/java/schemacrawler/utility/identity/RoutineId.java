/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.path;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;
import static us.fatehi.utility.Utility.isBlank;

import java.util.List;
import java.util.Set;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a procedure, function or routine of unknown kind, made of the identifier of its
 * schema, its name, its specific name and its kind. The schema is {@link SchemaId#NO_SCHEMA} for an
 * object that has neither a catalog nor a schema. The specific name ends the path, and tells
 * overloaded routines apart. It is the placeholder {@code *} when it is blank or exactly equal to
 * the name.
 *
 * @param schema Identifier of the schema, never null
 * @param name Name, never blank
 * @param specificName Specific name, or null when it is blank or equal to the name
 * @param kind Object type of the routine: {@code procedure}, {@code function} or {@code routine}
 */
public record RoutineId(
    SchemaId schema, String name, String specificName, ConceptualObjectType kind)
    implements ObjectId {

  private static final Set<ConceptualObjectType> TYPES =
      Set.of(
          ConceptualObjectType.procedure,
          ConceptualObjectType.function,
          ConceptualObjectType.routine);

  /** Validates the schema, name and kind, and turns a blank or equal specific name to null. */
  public RoutineId {
    requireParent(schema, "schema identifier");
    requireName(name, "a procedure or function name");
    requireParent(kind, "routine type");
    if (!TYPES.contains(kind)) {
      throw new IllegalArgumentException("<%s> is not the kind of a routine".formatted(kind));
    }
    if (isBlank(specificName) || specificName.equals(name)) {
      specificName = null;
    }
  }

  @Override
  public List<String> segments() {
    return path(schema, name, specificName);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(kind);
  }
}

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
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;

/**
 * Identifier of a sequence, made of the identifier of its schema and its name. The schema may be
 * null for an object that has neither a catalog nor a schema.
 *
 * @param schema Identifier of the schema, never null
 * @param name Name, never blank
 */
public record SequenceId(SchemaId schema, String name) implements ObjectId {

  /** Authority of a sequence identifiers. */
  public static final String AUTHORITY = "sequences";

  /** Validates the schema and the name. */
  public SequenceId {
    requireParent(schema, "schema identifier");
    requireName(name, "a sequence name");
  }

  @Override
  public String authority() {
    return AUTHORITY;
  }

  @Override
  public List<String> segments() {
    return List.of(joinParts(schema.fullName(), name));
  }
}

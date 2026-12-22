/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.schema.ConceptualObjectType.synonym;
import static schemacrawler.utility.identity.IdentitySupport.path;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a synonym, made of the identifier of its schema and its name. The schema is {@link
 * SchemaId#NO_SCHEMA} for an object that has neither a catalog nor a schema.
 *
 * @param schema Identifier of the schema, never null
 * @param name Name, never blank
 */
public record SynonymId(SchemaId schema, String name) implements ObjectId {

  /** Validates the schema and the name. */
  public SynonymId {
    requireParent(schema, "schema identifier");
    requireName(name, "a synonym name");
  }

  @Override
  public List<String> segments() {
    return path(schema, name);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(synonym);
  }
}

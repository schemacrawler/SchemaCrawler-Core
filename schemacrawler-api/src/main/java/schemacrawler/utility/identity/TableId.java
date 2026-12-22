/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.schema.ConceptualObjectType.table;
import static schemacrawler.utility.identity.IdentitySupport.path;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a table or view, made of the identifier of its schema and its name. The schema is
 * {@link SchemaId#NO_SCHEMA} for an object that has neither a catalog nor a schema. A view has the
 * identifier that a table of the same name would have.
 *
 * @param schema Identifier of the schema, never null
 * @param name Name, never blank
 */
public record TableId(SchemaId schema, String name) implements ObjectId {

  /** Validates the schema and the name. */
  public TableId {
    requireParent(schema, "schema identifier");
    requireName(name, "a table or view name");
  }

  @Override
  public List<String> segments() {
    return path(schema, name);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(table);
  }
}

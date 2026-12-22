/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.schema.ConceptualObjectType.schema;
import static schemacrawler.utility.identity.IdentitySupport.BLANK_SEGMENT;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;
import us.fatehi.utility.Utility;

/**
 * Identifier of a schema, made of its catalog and name. Either may be null, as some databases have
 * only catalogs and some have only schemas. Some databases have neither, and the identifier of
 * their objects holds {@link #NO_SCHEMA}. That identifier is blank, and is not the identifier of an
 * object itself, so it has no segments and no URI, although it has a {@linkplain #path() path}.
 *
 * @param catalog Catalog name, may be null
 * @param name Schema name, may be null
 */
public record SchemaId(String catalog, String name) implements ObjectId {

  /** The schema of an object that has neither a catalog nor a schema. */
  public static final SchemaId NO_SCHEMA = new SchemaId(null, null);

  /**
   * Checks if the schema has neither a catalog name nor a schema name.
   *
   * @return True if the schema is blank
   */
  public boolean isBlank() {
    return Utility.isBlank(catalog) && Utility.isBlank(name);
  }

  /**
   * Gets the path of the schema, which starts the path of every object in it: the catalog name and
   * the schema name, each {@code _} when it is blank.
   *
   * @return Path segments, the catalog name then the schema name
   */
  public List<String> path() {
    return List.of(
        Utility.isBlank(catalog) ? BLANK_SEGMENT : catalog,
        Utility.isBlank(name) ? BLANK_SEGMENT : name);
  }

  @Override
  public List<String> segments() {
    if (isBlank()) {
      throw new IllegalStateException("A blank schema has no identifier");
    }
    return path();
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(schema);
  }
}

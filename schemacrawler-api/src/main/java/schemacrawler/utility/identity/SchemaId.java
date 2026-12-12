/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.joinParts;

import java.util.List;
import us.fatehi.utility.Utility;

/**
 * Identifier of a schema, made of its catalog and name. Either may be null, as some databases have
 * only catalogs and some have only schemas. Some databases have neither, and the identifier of
 * their objects holds {@link #NO_SCHEMA}. That identifier is blank, and is not the identifier of an
 * object itself, so it has no segments and no URI.
 *
 * @param catalog Catalog name, may be null
 * @param name Schema name, may be null
 */
public record SchemaId(String catalog, String name) implements ObjectId {

  /** Authority of schema identifiers. */
  public static final String AUTHORITY = "schemas";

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
   * Gets the catalog and schema names joined with a dot, leaving out the one that is missing.
   *
   * @return Joined name, empty for a blank schema
   */
  public String fullName() {
    return joinParts(catalog, name);
  }

  @Override
  public String authority() {
    return AUTHORITY;
  }

  @Override
  public List<String> segments() {
    if (isBlank()) {
      throw new IllegalStateException("A blank schema has no identifier");
    }
    return List.of(fullName());
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.joinParts;
import static us.fatehi.utility.Utility.isBlank;

import java.util.List;

/**
 * Identifier of a schema, made of its catalog and name. Either may be null, as some databases have
 * only catalogs and some have only schemas, but not both.
 *
 * @param catalog Catalog name, may be null
 * @param name Schema name, may be null
 */
public record SchemaId(String catalog, String name) implements ObjectId {

  /** Authority of schema identifiers. */
  public static final String AUTHORITY = "schemas";

  /** Validates that the schema has a catalog or a name. */
  public SchemaId {
    if (isBlank(catalog) && isBlank(name)) {
      throw new IllegalArgumentException("No catalog name or schema name provided");
    }
  }

  /**
   * Gets the catalog and schema names joined with a dot, leaving out the one that is missing.
   *
   * @return Joined name, never blank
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
    return List.of(fullName());
  }
}

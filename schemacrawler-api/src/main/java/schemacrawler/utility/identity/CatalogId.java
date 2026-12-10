/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.requireName;

import java.util.List;

/**
 * Identifier of a catalog.
 *
 * @param name Catalog name, never blank
 */
public record CatalogId(String name) implements ObjectId {

  /** Authority of catalog identifiers. */
  public static final String AUTHORITY = "catalogs";

  /** Validates the name. */
  public CatalogId {
    requireName(name, "catalog name");
  }

  @Override
  public String authority() {
    return AUTHORITY;
  }

  @Override
  public List<String> segments() {
    return List.of(name);
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.child;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a column of a constraint or index, made of the identifier of the key and the name
 * of the column. Its type is {@code key_column}, and its URI has the type of the key in front of
 * the marker {@link ObjectId#KEY_COLUMN}, so that a constraint and an index of one name keep their
 * key columns apart. For a foreign key the name is that of the referencing column. The position of
 * the column in the key is not part of the identifier.
 *
 * @param key Identifier of the constraint or index, never null
 * @param name Name of the column, never blank
 */
public record KeyColumnId(KeyId key, String name) implements ObjectId {

  /** Validates the key and the name. */
  public KeyColumnId {
    requireParent(key, "key identifier");
    requireName(name, "a key column name");
  }

  @Override
  public List<String> segments() {
    return child(key, name);
  }

  @Override
  public ConceptualObjectType type() {
    return ConceptualObjectType.key_column;
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.schema.ConceptualObjectType.trigger;
import static schemacrawler.utility.identity.IdentitySupport.child;
import static schemacrawler.utility.identity.IdentitySupport.requireName;
import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.List;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Identifier of a trigger, made of the identifier of its table and its name.
 *
 * @param table Identifier of the table, never null
 * @param name Name, never blank
 */
public record TriggerId(TableId table, String name) implements ObjectId {

  /** Validates the table and the name. */
  public TriggerId {
    requireParent(table, "table identifier");
    requireName(name, "a trigger name");
  }

  @Override
  public List<String> segments() {
    return child(table, name);
  }

  @Override
  public ConceptualObjectType type() {
    return IdentifierTypes.of(trigger);
  }
}

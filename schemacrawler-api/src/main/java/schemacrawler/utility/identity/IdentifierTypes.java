/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import schemacrawler.schema.ConceptualObjectType;
import us.fatehi.utility.UtilityMarker;

/** Finds the identifier type of an object from its object type. */
@UtilityMarker
final class IdentifierTypes {

  /**
   * Finds the identifier type: the top concept that the object type descends from, except that an
   * object type below {@code table_constraint} or {@code routine} keeps its own name.
   *
   * @param objectType Object type, never null
   * @return Identifier type, such as {@code table} for a view, {@code primary_key} or {@code
   *     function}
   */
  static ConceptualObjectType of(final ConceptualObjectType objectType) {
    ConceptualObjectType type = objectType;
    while (type.broader().isPresent()) {
      final ConceptualObjectType broader = type.broader().get();
      if (broader == ConceptualObjectType.table_constraint
          || broader == ConceptualObjectType.routine) {
        return type;
      }
      type = broader;
    }
    return type;
  }

  private IdentifierTypes() {
    // Prevent instantiation
  }
}

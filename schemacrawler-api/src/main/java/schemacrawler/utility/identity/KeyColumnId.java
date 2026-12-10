/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static schemacrawler.utility.identity.IdentitySupport.requireParent;

import java.util.ArrayList;
import java.util.List;

/**
 * Identifier of a column of a constraint or index, made of the identifier of the key and the
 * position of the column in the key, counting from 1.
 *
 * @param key Identifier of the constraint or index, never null
 * @param position Position of the column in the key, at least 1
 */
public record KeyColumnId(KeyId key, int position) implements ObjectId {

  /** Validates the key and the position. */
  public KeyColumnId {
    requireParent(key, "key identifier");
    if (position < 1) {
      throw new IllegalArgumentException("Key column position <%d> is below 1".formatted(position));
    }
  }

  @Override
  public String authority() {
    return key.authority();
  }

  @Override
  public List<String> segments() {
    final List<String> segments = new ArrayList<>(key.segments());
    segments.add(String.valueOf(position));
    return List.copyOf(segments);
  }
}

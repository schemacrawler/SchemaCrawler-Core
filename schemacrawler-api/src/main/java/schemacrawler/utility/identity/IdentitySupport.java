/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.util.ArrayList;
import java.util.List;
import us.fatehi.utility.UtilityMarker;

/** Helpers shared by the identifier records. */
@UtilityMarker
final class IdentitySupport {

  /** Appends a collection word and a name to the segments of a parent identifier. */
  static List<String> child(final ObjectId parent, final String collection, final String name) {
    final List<String> segments = new ArrayList<>(parent.segments());
    segments.add(collection);
    segments.add(name);
    return List.copyOf(segments);
  }

  /** Joins the present parts of a name with dots, as SchemaCrawler's full names do. */
  static String joinParts(final String... parts) {
    final StringBuilder buffer = new StringBuilder();
    for (final String part : parts) {
      if (isBlank(part)) {
        continue;
      }
      if (buffer.length() > 0) {
        buffer.append('.');
      }
      buffer.append(part);
    }
    return buffer.toString();
  }

  static String requireName(final String name, final String description) {
    if (isBlank(name)) {
      throw new IllegalArgumentException("No %s provided".formatted(description));
    }
    return name;
  }

  static <T> T requireParent(final T parent, final String description) {
    return requireNonNull(parent, "No %s provided".formatted(description));
  }

  private IdentitySupport() {
    // Prevent instantiation
  }
}

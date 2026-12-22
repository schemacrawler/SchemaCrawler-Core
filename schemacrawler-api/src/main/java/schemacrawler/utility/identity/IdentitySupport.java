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

  /** Appends a name to the segments of a parent identifier. */
  static List<String> child(final ObjectId parent, final String name) {
    final List<String> segments = new ArrayList<>(parent.segments());
    segments.add(name);
    return List.copyOf(segments);
  }

  /** The segment that stands for a blank catalog name, schema name or specific name. */
  static final String BLANK_SEGMENT = "_";

  /**
   * Gets the path of an object of a schema: the catalog name, the schema name and the names. A name
   * that is blank is {@code _}, so each part keeps its position.
   */
  static List<String> path(final SchemaId schema, final String... names) {
    final List<String> path = new ArrayList<>(schema.path());
    for (final String name : names) {
      path.add(isBlank(name) ? BLANK_SEGMENT : name);
    }
    return List.copyOf(path);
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

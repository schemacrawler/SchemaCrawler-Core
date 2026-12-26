/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import us.fatehi.utility.UtilityMarker;

/** Helpers shared by the identifier records. */
@UtilityMarker
final class IdentitySupport {

  private static final Pattern UUID_SCOPE =
      Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
  private static final Pattern DOMAIN_SCOPE =
      Pattern.compile(
          "%1$s(?:\\.%1$s)+/((?:[A-Za-z0-9._~-]|%%[0-9A-F]{2})+)"
              .formatted("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"));

  /** Appends a name to the segments of a parent identifier. */
  static List<String> child(final ObjectId parent, final String name) {
    final List<String> segments = new ArrayList<>(parent.segments());
    segments.add(name);
    return List.copyOf(segments);
  }

  /**
   * Gets the path of an object of a schema: the catalog name, the schema name and the names. A name
   * that is blank is the empty string, so each part keeps its position.
   */
  static List<String> path(final SchemaId schema, final String... names) {
    final List<String> path = new ArrayList<>(schema.path());
    for (final String name : names) {
      path.add(segment(name));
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

  static String requireScope(final String databaseScope) {
    if (!isScope(databaseScope)) {
      throw new IllegalArgumentException(
          "Invalid scope <%s>: it must be *, a lower-case UUID, or domain/name, such as example.com/books"
              .formatted(databaseScope));
    }
    return databaseScope;
  }

  /**
   * Gets the segment for a name, which is the name as it is stored, including leading and trailing
   * white space. A blank name is the empty string.
   */
  static String segment(final String name) {
    return isBlank(name) ? "" : name;
  }

  private static boolean isScope(final String databaseScope) {
    if (databaseScope == null) {
      return false;
    }
    if (ObjectId.PLACEHOLDER.equals(databaseScope) || UUID_SCOPE.matcher(databaseScope).matches()) {
      return true;
    }
    final Matcher domainScope = DOMAIN_SCOPE.matcher(databaseScope);
    if (!domainScope.matches()) {
      return false;
    }
    // The name part has exactly one encoding
    final String name = domainScope.group(1);
    return new SegmentEncoder().apply(URLDecoder.decode(name, UTF_8)).equals(name);
  }

  private IdentitySupport() {
    // Prevent instantiation
  }
}

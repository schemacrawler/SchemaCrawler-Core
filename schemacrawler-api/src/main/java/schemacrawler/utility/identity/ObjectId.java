/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import java.io.Serializable;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Durable identifier of a database object. An identifier holds only the constituent names of the
 * object, and converts to a {@code catalog://} URI when asked. It depends on nothing but the JDK,
 * so it can be adapted to the IRI type of any library.
 */
public sealed interface ObjectId extends Serializable
    permits CatalogId,
        SchemaId,
        TableId,
        RoutineId,
        SequenceId,
        SynonymId,
        ColumnId,
        KeyId,
        TriggerId,
        KeyColumnId {

  /** The URI scheme of every identifier. */
  String SCHEME = "catalog";

  /**
   * Gets the authority of the identifier, which says what kind of object the root of the identifier
   * is, such as {@code tables}.
   *
   * @return Authority, never blank
   */
  String authority();

  /**
   * Gets the raw, unencoded path segments of the identifier. The catalog, schema and name of a root
   * object are joined with dots into one segment, and a dependent object adds the segments of its
   * parent, a constant collection word and its own name.
   *
   * @return Path segments, never empty
   */
  List<String> segments();

  /**
   * Converts the identifier to a URI. Non-ASCII characters are kept; use {@link
   * URI#toASCIIString()} for the percent-encoded ASCII form.
   *
   * @return URI of the identifier
   */
  default URI toUri() {
    final NameEncoder encoder = new SegmentEncoder();
    final String path = segments().stream().map(encoder).collect(Collectors.joining("/"));
    final String uri = SCHEME + "://" + authority() + "/" + path;
    try {
      return new URI(uri);
    } catch (final URISyntaxException e) {
      throw new IllegalStateException(
          "Could not construct a valid URI from <%s>".formatted(uri), e);
    }
  }
}

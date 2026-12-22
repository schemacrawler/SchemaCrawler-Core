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
import schemacrawler.schema.ConceptualObjectType;

/**
 * Durable identifier of a database object. An identifier holds only the constituent names of the
 * object, and converts to a {@code urn:schemacrawler:<type>:<path>} URI when asked. It depends on
 * nothing but the JDK and the object types of Core, so it can be adapted to the IRI type of any
 * library. Identifiers are local to the catalog described, and do not say which database an object
 * belongs to.
 */
public sealed interface ObjectId extends Serializable
    permits SchemaId,
        TableId,
        RoutineId,
        SequenceId,
        SynonymId,
        ColumnId,
        KeyId,
        TriggerId,
        KeyColumnId {

  /** The marker of a key column identifier, which follows the type of its key. */
  String KEY_COLUMN = "key_column";

  /** The namespace identifier of every identifier. */
  String NAMESPACE = "schemacrawler";

  /** The URI scheme of every identifier. */
  String SCHEME = "urn";

  /**
   * Gets the raw, unencoded path segments of the identifier: the schema path, then the names of the
   * object and of its ancestors below the schema. A routine's specific name is the last segment
   * when it is not blank and differs from the name.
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
    final String type =
        this instanceof final KeyColumnId keyColumn
            ? keyColumn.key().type().name() + ":" + KEY_COLUMN
            : type().name();
    final String uri = SCHEME + ":" + NAMESPACE + ":" + type + ":" + path;
    try {
      return new URI(uri);
    } catch (final URISyntaxException e) {
      throw new IllegalStateException(
          "Could not construct a valid URI from <%s>".formatted(uri), e);
    }
  }

  /**
   * Gets the type of the identifier, which says what kind of object the path names, such as {@code
   * table} for a table or a view, {@code primary_key} or {@code routine}. It is the top concept of
   * the object type, except below {@code table_constraint}. The type of a key column is {@code
   * key_column}, and its URI has the type of its key in front of the key column marker.
   *
   * @return Type, never null
   */
  ConceptualObjectType type();
}

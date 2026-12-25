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
 * object, and converts to a {@code urn:dbcatalog:v0:<scope>:<type>:<path>} URI when asked, as the
 * {@code dbcatalog} URN specification defines. It depends on nothing but the JDK and the object
 * types of Core, so it can be adapted to the IRI type of any library. The scope is the caller's, or
 * else the placeholder. With the placeholder, an identifier is local to the description that
 * contains it, and does not say which database the object belongs to.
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

  /** The segment that stands for a catalog name, schema name or specific name that is blank. */
  String PLACEHOLDER = "*";

  /** The namespace identifier of every identifier. */
  String NAMESPACE = "dbcatalog";

  /** The default scope, which is the placeholder for an unavailable scope. */
  String SCOPE = PLACEHOLDER;

  /**
   * The version of the {@code dbcatalog} syntax, which is provisional until the registration review
   * of the namespace is complete, and then becomes {@code v1}.
   */
  String VERSION = "v0";

  /** The URI scheme of every identifier. */
  String SCHEME = "urn";

  /**
   * Checks that a scope is valid, as the {@code dbcatalog} URN specification defines it: the
   * placeholder {@code *}, a lower-case UUID, or {@code domain/name}, with a lower-case domain and
   * a name encoded as a path segment is. The scope is not re-encoded.
   *
   * @param databaseScope Scope to check
   * @return The scope, unchanged
   * @throws IllegalArgumentException If the scope is not valid
   */
  static String requireScope(final String databaseScope) {
    return IdentitySupport.requireScope(databaseScope);
  }

  /**
   * Gets the raw, unencoded path segments of the identifier: the schema path, then the names of the
   * object and of its ancestors below the schema. A catalog name, a schema name or a routine's
   * specific name that is blank is the empty string, which {@code toUri()} writes as the
   * placeholder {@code *}.
   *
   * @return Path segments, never empty
   */
  List<String> segments();

  /**
   * Converts the identifier to a URI with the placeholder scope {@link #SCOPE}. Non-ASCII
   * characters are kept; use {@link URI#toASCIIString()} for the percent-encoded ASCII form.
   *
   * @return URI of the identifier
   */
  default URI toUri() {
    return toUri(SCOPE);
  }

  /**
   * Converts the identifier to a URI with a given scope, which says which database the object
   * belongs to. The scope is not part of the identifier.
   *
   * @param databaseScope Scope, as {@link #requireScope(String)} accepts it
   * @return URI of the identifier
   * @throws IllegalArgumentException If the scope is not valid
   */
  default URI toUri(final String databaseScope) {
    requireScope(databaseScope);
    final NameEncoder encoder = new SegmentEncoder();
    final String path =
        segments().stream()
            .map(segment -> segment.isEmpty() ? PLACEHOLDER : encoder.apply(segment))
            .collect(Collectors.joining("/"));
    final String type =
        this instanceof final KeyColumnId keyColumn
            ? keyColumn.key().type().name() + ":" + KEY_COLUMN
            : type().name();
    final String uri =
        SCHEME + ":" + NAMESPACE + ":" + VERSION + ":" + databaseScope + ":" + type + ":" + path;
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

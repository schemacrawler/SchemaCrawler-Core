/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.requireNotBlank;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

abstract class AbstractLightDatabaseObject implements DatabaseObject, Serializable {

  @Serial private static final long serialVersionUID = 1L;

  private final Schema schema;
  private final String name;
  private final Map<String, Object> attributes = new HashMap<>();
  private String remarks;
  private Table qualifyingTable;

  AbstractLightDatabaseObject(final Schema schema, final String name) {
    this(schema, name, true);
  }

  /**
   * Creates an object that may have no name, as a key or a constraint that the database did not
   * name, in which case its name and its full name are empty.
   */
  AbstractLightDatabaseObject(final Schema schema, final String name, final boolean nameRequired) {
    this.schema = requireNonNull(schema, "No schema provided");
    if (nameRequired) {
      this.name = requireNotBlank(name, "No table name provided");
    } else {
      this.name = isBlank(name) ? "" : name;
    }
  }

  @Override
  public int compareTo(final NamedObject o) {
    return Comparator.comparing(NamedObject::key).compare(this, o);
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) {
      return true;
    }
    if (obj instanceof final NamedObject other) {
      return Objects.equals(key(), other.key());
    }
    return false;
  }

  @Override
  public final <T> T getAttribute(final String name) {
    return (T) attributes.get(name);
  }

  @Override
  public final <T> T getAttribute(final String name, final T defaultValue)
      throws ClassCastException {
    if (hasAttribute(name)) {
      return getAttribute(name);
    }
    return defaultValue;
  }

  @Override
  public final Map<String, Object> getAttributes() {
    return attributes;
  }

  @Override
  public String getFullName() {
    if (qualifyingTable != null) {
      return name.isEmpty() ? "" : qualifyingTable.getFullName() + "." + name;
    }
    final StringBuilder buffer = new StringBuilder();
    buffer.append(schema.getFullName());
    if (!buffer.isEmpty()) {
      buffer.append(".");
    }
    buffer.append(getName());
    return buffer.toString();
  }

  @Override
  public String getName() {
    return name;
  }

  @Override
  public String getRemarks() {
    return remarks == null ? "" : remarks;
  }

  @Override
  public Schema getSchema() {
    return schema;
  }

  @Override
  public final boolean hasAttribute(final String name) {
    return attributes.containsKey(name);
  }

  @Override
  public int hashCode() {
    return key().hashCode();
  }

  @Override
  public final boolean hasRemarks() {
    return !isBlank(remarks);
  }

  @Override
  public NamedObjectKey key() {
    return schema.key().with(name);
  }

  @Override
  public final <T> Optional<T> lookupAttribute(final String name) {
    return Optional.ofNullable(getAttribute(name));
  }

  @Override
  public final void removeAttribute(final String name) {
    attributes.remove(name);
  }

  @Override
  public final <T> void setAttribute(final String name, final T value) {
    attributes.put(name, value);
  }

  @Override
  public final void setRemarks(final String remarks) {
    this.remarks = remarks;
  }

  @Override
  public String toString() {
    return getFullName();
  }

  @Override
  public void withQuoting(final Identifiers identifiers) {
    // No-op
  }

  /**
   * Makes the full name of this object its name qualified by a table, as it is for a real key,
   * index or trigger, instead of qualified by its schema. An unnamed object has an empty full name.
   */
  final void qualifyNameWith(final Table table) {
    qualifyingTable = requireNonNull(table, "No table provided");
  }
}

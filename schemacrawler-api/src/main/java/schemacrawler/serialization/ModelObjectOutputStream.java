/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static java.util.Objects.requireNonNull;
import static schemacrawler.serialization.ModelObjectInputStream.MAX_ARRAY_LENGTH;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.InvalidObjectException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Array;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/**
 * Finds what a ModelObjectInputStream with the same policy would not read. The first such thing is
 * reported by verify, after writing. Throwing while writing would lose the reason, since Java then
 * writes the exception to the stream, and its classes are not permitted either.
 */
final class ModelObjectOutputStream extends ObjectOutputStream {

  private final DeserializationPolicy policy;
  private IOException violation;

  ModelObjectOutputStream(final OutputStream out, final DeserializationPolicy policy)
      throws IOException {
    super(requireNonNull(out, "No output stream provided"));
    this.policy = requireNonNull(policy, "No deserialization policy provided");
    enableReplaceObject(true);
  }

  @Override
  protected void annotateClass(final Class<?> clazz) {
    if (!policy.permits(clazz.getName())) {
      report(new InvalidClassException(clazz.getName(), "Class is not permitted"));
    }
  }

  @Override
  protected void annotateProxyClass(final Class<?> clazz) {
    report(new InvalidClassException("Dynamic proxies are not permitted"));
  }

  /** Replaces nothing, but sees every object, so that its length can be checked. */
  @Override
  protected Object replaceObject(final Object object) {
    if (allocationLength(object) > MAX_ARRAY_LENGTH) {
      report(
          new InvalidObjectException(
              "More than %d elements in one array or collection".formatted(MAX_ARRAY_LENGTH)));
    }
    return object;
  }

  void verify() throws IOException {
    if (violation != null) {
      throw violation;
    }
  }

  /** Length of the array that reading the object allocates. */
  private long allocationLength(final Object object) {
    if (object == null) {
      return 0;
    }
    if (object.getClass().isArray()) {
      return Array.getLength(object);
    }
    if (object instanceof final List<?> list) {
      return list.size();
    }
    if (object instanceof final HashMap<?, ?> map) {
      return tableLength(map.size());
    }
    if (object instanceof final HashSet<?> set) {
      return tableLength(set.size());
    }
    return 0;
  }

  private void report(final IOException reason) {
    if (violation == null) {
      violation = reason;
    }
  }

  /** Hash tables are read into an array whose length is a power of two. */
  private long tableLength(final int size) {
    return Long.highestOneBit((long) (size / 0.75f)) << 1;
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputFilter.Status;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;
import java.util.logging.Level;
import java.util.logging.Logger;
import us.fatehi.utility.string.StringFormat;

/** Reads only the classes that a policy permits, and no dynamic proxies. */
final class ModelObjectInputStream extends ObjectInputStream {

  private static final Logger LOGGER = Logger.getLogger(ModelObjectInputStream.class.getName());

  /** Arrays are allocated from a length in the stream, before their elements are read. */
  private static final int MAX_ARRAY_LENGTH = 5_000_000;

  private final DeserializationPolicy policy;

  ModelObjectInputStream(final InputStream in, final DeserializationPolicy policy)
      throws IOException {
    super(requireNonNull(in, "No input stream provided"));
    this.policy = requireNonNull(policy, "No deserialization policy provided");
    // Keep any filter that is set for the whole JVM
    setObjectInputFilter(
        ObjectInputFilter.merge(
            info -> info.arrayLength() > MAX_ARRAY_LENGTH ? Status.REJECTED : Status.UNDECIDED,
            getObjectInputFilter()));
  }

  @Override
  protected Class<?> resolveClass(final ObjectStreamClass objectStreamClass)
      throws IOException, ClassNotFoundException {
    final String className = objectStreamClass.getName();
    if (!policy.permits(className)) {
      throw new InvalidClassException(className, "Class is not permitted");
    }
    LOGGER.log(Level.FINER, new StringFormat("Deserializing class <%s>", className));
    return super.resolveClass(objectStreamClass);
  }

  @Override
  protected Class<?> resolveProxyClass(final String[] interfaces) throws IOException {
    throw new InvalidClassException("Dynamic proxies are not permitted");
  }
}

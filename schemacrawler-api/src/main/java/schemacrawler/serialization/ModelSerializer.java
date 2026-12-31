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
import java.io.OutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import us.fatehi.utility.string.StringFormat;

/**
 * Reads and writes one kind of model using Java serialization. Streams belong to the caller, and
 * are not closed.
 *
 * @param <M> Type of model
 */
public abstract class ModelSerializer<M extends Serializable> {

  private static final Logger LOGGER = Logger.getLogger(ModelSerializer.class.getName());

  private final Class<M> modelClass;
  private final DeserializationPolicy policy;

  protected ModelSerializer(final Class<M> modelClass, final DeserializationPolicy policy) {
    this.modelClass = requireNonNull(modelClass, "No model class provided");
    this.policy = requireNonNull(policy, "No deserialization policy provided");
  }

  public final M read(final InputStream in) {
    requireNonNull(in, "No input stream provided");
    LOGGER.log(Level.FINE, new StringFormat("Deserializing %s", modelClass.getSimpleName()));
    try {
      final M model = modelClass.cast(new ModelObjectInputStream(in, policy).readObject());
      requireNonNull(model, "No model was serialized");
      return restore(model);
    } catch (final ClassNotFoundException | IOException | RuntimeException | StackOverflowError e) {
      // Corrupt input can fail in any of these ways
      throw new ExecutionRuntimeException(
          "Cannot deserialize %s".formatted(modelClass.getSimpleName()), e);
    }
  }

  public final void write(final M model, final OutputStream out) {
    requireNonNull(model, "No model provided");
    requireNonNull(out, "No output stream provided");
    LOGGER.log(Level.FINE, new StringFormat("Serializing %s", modelClass.getSimpleName()));
    try {
      final ModelObjectOutputStream objectOut = new ModelObjectOutputStream(out, policy);
      objectOut.writeObject(model);
      objectOut.flush();
      objectOut.verify();
    } catch (final IOException e) {
      throw new UncheckedIOException(
          "Cannot serialize %s: %s".formatted(modelClass.getSimpleName(), e.getMessage()), e);
    }
  }

  /**
   * Rebuilds any state that is not serialized.
   *
   * @param model Model that was just read
   * @return Model that is ready to use
   */
  protected M restore(final M model) {
    return model;
  }
}

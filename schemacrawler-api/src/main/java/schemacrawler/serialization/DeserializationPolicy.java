/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static java.util.Objects.requireNonNull;

import java.util.function.Predicate;
import us.fatehi.utility.Utility;

/**
 * Decides which classes may be deserialized. Denied classes are never permitted. Common Java
 * classes are permitted, along with the classes that a model needs.
 */
public final class DeserializationPolicy {

  /**
   * Creates a policy for a model.
   *
   * @param classNamePatterns Regular expressions for the class names that the model needs
   * @return Policy
   */
  public static DeserializationPolicy allowing(final String... classNamePatterns) {
    requireNonNull(classNamePatterns, "No class name patterns provided");
    return new DeserializationPolicy(Utility.patternsToPredicate(classNamePatterns));
  }

  private final Predicate<String> permitted;

  private DeserializationPolicy(final Predicate<String> modelClasses) {
    permitted =
        Predicate.not(new DeniedClassesFilter()).and(new AllowedClassesFilter().or(modelClasses));
  }

  public boolean permits(final String className) {
    return permitted.test(className);
  }
}

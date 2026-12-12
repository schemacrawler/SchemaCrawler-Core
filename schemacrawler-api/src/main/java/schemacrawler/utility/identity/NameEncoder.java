/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import java.util.function.UnaryOperator;

/**
 * Encodes a name so that it can be used as part of an IRI. An encoder is a function from a name to
 * its encoded form, and gives an empty string for null.
 */
@FunctionalInterface
public interface NameEncoder extends UnaryOperator<String> {}

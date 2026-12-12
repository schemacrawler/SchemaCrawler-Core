/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

/** Identifier of an object that has key columns: a constraint, a foreign key or an index. */
public sealed interface KeyId extends ObjectId permits ConstraintId, ForeignKeyId, IndexId {}

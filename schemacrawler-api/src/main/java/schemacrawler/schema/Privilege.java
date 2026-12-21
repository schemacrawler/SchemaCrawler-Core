/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schema;

import java.util.Collection;

/** Represents a privilege of a table or column. */
public interface Privilege<D extends DatabaseObject> extends NamedObject, ContainedObject<D> {

  Collection<Grant<D>> getGrants();

  /**
   * Gets the privilege type, which is the same as the name of the privilege.
   *
   * @return Privilege type
   */
  String getPrivilegeType();
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.schema;

import java.io.Serializable;
import us.fatehi.utility.OptionalBoolean;

public interface Grant<D extends DatabaseObject>
    extends Serializable, Comparable<Grant<D>>, ContainedObject<Privilege<D>> {

  /**
   * Gets the grantee.
   *
   * @return Grantee
   */
  String getGrantee();

  /**
   * Gets the grantor.
   *
   * @return Grantor
   */
  String getGrantor();

  /**
   * Gets the object that the privilege is granted on, which is a table or a column.
   *
   * @return Object the privilege is granted on
   */
  D getGrantedOn();

  /**
   * Gets whether the privilege is grantable, which may not be known.
   *
   * @return Is grantable, or unknown
   */
  OptionalBoolean getGrantable();

  /**
   * Gets the privilege type, which is the name of the privilege that contains this grant.
   *
   * @return Privilege type
   */
  String getPrivilegeType();

  /**
   * If the privilege is grantable.
   *
   * @return Is grantable
   */
  boolean isGrantable();
}

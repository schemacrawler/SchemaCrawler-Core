/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static java.util.Comparator.naturalOrder;
import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import schemacrawler.namedobject.AbstractNamedObject;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Grant;
import schemacrawler.schema.Privilege;
import us.fatehi.utility.OptionalBoolean;

/** Represents a privilege of a table or column. */
final class MutablePrivilege<D extends DatabaseObject> extends AbstractNamedObject
    implements Privilege<D> {

  final class PrivilegeGrant implements Grant<D> {

    @Serial private static final long serialVersionUID = 356151825191631484L;

    private final String grantee;
    private final String grantor;
    private final OptionalBoolean grantable;

    PrivilegeGrant(final String grantor, final String grantee, final OptionalBoolean grantable) {
      this.grantor = trimToEmpty(grantor);
      this.grantee = trimToEmpty(grantee);
      this.grantable = requireNonNull(grantable, "Grantable not provided");
    }

    /**
     * {@inheritDoc}
     *
     * <p>NOTE: compareTo is not compatible with equals. equals compares the full name of a database
     * object, but compareTo uses more fields to define a "natural" sorting order. compareTo may
     * return incorrect results until the object is fully built by SchemaCrawler.
     */
    @Override
    public int compareTo(final Grant<D> otherGrant) {
      if (this == otherGrant) {
        return 0;
      }
      if (otherGrant == null) {
        return 1;
      }
      return GRANT_COMPARATOR.compare(this, otherGrant);
    }

    @Override
    public boolean equals(final Object obj) {
      if (this == obj) {
        return true;
      }
      if (obj == null || getClass() != obj.getClass()) {
        return false;
      }
      final PrivilegeGrant other = (PrivilegeGrant) obj;
      return Objects.equals(getParent(), other.getParent())
          && Objects.equals(grantor, other.grantor)
          && Objects.equals(grantee, other.grantee)
          && grantable == other.grantable;
    }

    /** {@inheritDoc} */
    @Override
    public OptionalBoolean getGrantable() {
      return grantable;
    }

    /** {@inheritDoc} */
    @Override
    public D getGrantedOn() {
      return getParent().getParent();
    }

    /** {@inheritDoc} */
    @Override
    public String getGrantee() {
      return grantee;
    }

    /** {@inheritDoc} */
    @Override
    public String getGrantor() {
      return grantor;
    }

    @Override
    public Privilege<D> getParent() {
      return MutablePrivilege.this;
    }

    /** {@inheritDoc} */
    @Override
    public String getPrivilegeType() {
      return getParent().getPrivilegeType();
    }

    @Override
    public int hashCode() {
      return Objects.hash(getParent(), grantee, grantor, grantable);
    }

    /** {@inheritDoc} */
    @Override
    public boolean isGrantable() {
      return grantable.toBoolean(false);
    }

    @Override
    public String toString() {
      return "%s --> %s%s"
          .formatted(
              trimToEmpty(grantor),
              trimToEmpty(grantee),
              grantable == OptionalBoolean.true_value ? " (grantable)" : "");
    }
  }

  @Serial private static final long serialVersionUID = -1117664231494271886L;

  private static final Comparator<Grant<?>> GRANT_COMPARATOR =
      Comparator.comparing(
              (final Grant<?> grant) -> grant.getPrivilegeType(),
              Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER))
          .thenComparing(grant -> grant.getGrantedOn())
          .thenComparing(Grant::getGrantor, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER))
          .thenComparing(Grant::getGrantee, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER))
          .thenComparing(Grant::isGrantable)
          .thenComparing(Grant::getGrantable);

  private final DatabaseObjectReference<D> parent;
  private final Set<Grant<D>> grants;

  MutablePrivilege(final DatabaseObjectReference<D> parent, final String name) {
    super(name);
    this.parent = requireNonNull(parent, "Parent of privilege not provided");
    grants = ConcurrentHashMap.newKeySet();
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) {
      return true;
    }
    if (!super.equals(obj) || !(obj instanceof MutablePrivilege)) {
      return false;
    }
    return Objects.equals(parent, ((MutablePrivilege<?>) obj).getParent());
  }

  @Override
  public String getFullName() {
    return getName();
  }

  @Override
  public Collection<Grant<D>> getGrants() {
    final List<Grant<D>> values = new ArrayList<>(grants);
    values.sort(naturalOrder());
    return values;
  }

  @Override
  public D getParent() {
    return parent.get();
  }

  @Override
  public String getPrivilegeType() {
    return getName();
  }

  @Override
  public int hashCode() {
    return Objects.hash(super.hashCode(), parent);
  }

  void addGrant(final String grantor, final String grantee, final OptionalBoolean grantable) {
    if (!isBlank(grantor) || !isBlank(grantee)) {
      grants.add(new PrivilegeGrant(grantor, grantee, grantable));
    }
  }
}

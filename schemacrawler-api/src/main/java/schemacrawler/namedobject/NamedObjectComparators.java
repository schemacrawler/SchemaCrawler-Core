/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.namedobject;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsFirst;
import static us.fatehi.utility.Utility.convertForComparison;

import java.util.Comparator;
import java.util.Objects;
import schemacrawler.schema.BaseColumn;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DatabaseUser;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.KeyColumn;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.Schema;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.Trigger;
import schemacrawler.schema.TypedObject;
import us.fatehi.utility.UtilityMarker;

/** Reusable comparison stages for named objects. */
@UtilityMarker
public final class NamedObjectComparators {

  public static final Comparator<NamedObject> NORMALIZED_NAME_COMPARATOR =
      nullsFirst(
          comparing(NamedObject::getFullName, NamedObjectComparators::compareNormalizedText));

  public static final Comparator<NamedObject> EXACT_KEY_COMPARATOR =
      nullsFirst(comparing(NamedObject::key, nullsFirst(naturalOrder())));

  public static final Comparator<NamedObject> NAME_THEN_KEY_COMPARATOR =
      NORMALIZED_NAME_COMPARATOR.thenComparing(EXACT_KEY_COMPARATOR);

  public static final Comparator<NamedObject> TYPED_OBJECT_COMPARATOR =
      nullsFirst(NamedObjectComparators::compareTypes);

  public static final Comparator<NamedObject> DATABASE_OBJECT_SIMPLE_TYPE_COMPARATOR =
      nullsFirst(NamedObjectComparators::compareDatabaseObjects)
          .thenComparing(NamedObjectComparators::compareDependantObjects);

  /** Compares structural order, type, and normalized name without a terminal identity key. */
  public static final Comparator<NamedObject> DATABASE_OBJECT_FIELDS_COMPARATOR =
      nullsFirst(
          DATABASE_OBJECT_SIMPLE_TYPE_COMPARATOR
              .thenComparing(TYPED_OBJECT_COMPARATOR)
              .thenComparing(NORMALIZED_NAME_COMPARATOR));

  private static int compareDatabaseObjects(
      final NamedObject object, final NamedObject otherObject) {
    if (object == otherObject) {
      return 0;
    }
    if (object instanceof final DatabaseObject databaseObject
        && otherObject instanceof final DatabaseObject otherDatabaseObject) {
      final int schemaComparison =
          NamedObjectSort.natural.compare(
              databaseObject.getSchema(), otherDatabaseObject.getSchema());
      if (schemaComparison != 0) {
        return schemaComparison;
      }
    }
    return Integer.compare(databaseObjectOrder(object), databaseObjectOrder(otherObject));
  }

  private static int compareDependantObjects(
      final NamedObject object, final NamedObject otherObject) {
    if (object == otherObject) {
      return 0;
    }
    if (object instanceof final DependantObject<?> dependantObject
        && otherObject instanceof final DependantObject<?> otherDependantObject) {
      final int parentComparison =
          NamedObjectSort.natural.compare(
              dependantObject.getParent(), otherDependantObject.getParent());
      if (parentComparison != 0) {
        return parentComparison;
      }
      return Integer.compare(
          dependantObjectOrder(dependantObject), dependantObjectOrder(otherDependantObject));
    }
    return 0;
  }

  private static int compareNormalizedText(final String text, final String otherText) {
    return Objects.compare(
        convertForComparison(text), convertForComparison(otherText), naturalOrder());
  }

  private static int compareTypes(final NamedObject object, final NamedObject otherObject) {
    final int nullComparison = Comparator.nullsFirst(null).compare(object, otherObject);
    if (nullComparison != 0 || object == otherObject) {
      return nullComparison;
    }

    if (object instanceof final TypedObject typedObject
        && otherObject instanceof final TypedObject otherTypedObject) {
      try {
        final Comparable type = typedObject.getType();
        final Comparable otherType = otherTypedObject.getType();
        if (type == otherType) {
          return 0;
        }
        if (type == null) {
          return -1;
        }
        if (otherType == null) {
          return 1;
        }
        final int typeCompareTo = type.compareTo(otherType);
        if (typeCompareTo != 0) {
          return typeCompareTo;
        }
      } catch (final Exception e) {
        // Ignore, since getType() may not be implemented by partial database objects
      }
    }
    return 0;
  }

  private static int databaseObjectOrder(final NamedObject object) {
    if (object instanceof Catalog) {
      throw new UnsupportedOperationException("Cannot sort catalogs");
    }
    if (object instanceof Schema) {
      return 1;
    }
    if (object instanceof DependantObject<?>) {
      return 6;
    }
    if (object instanceof final DatabaseObject databaseObject) {
      final ConceptualObjectType type = ConceptualObjectType.of(databaseObject).orElse(null);
      if (type == null) {
        return 9;
      }
      return switch (type) {
        case table -> 2;
        case view -> 3;
        case procedure -> 4;
        case function -> 5;
        case sequence -> 7;
        case synonym -> 8;
        default -> 9;
      };
    }
    if (object instanceof DatabaseUser) {
      return 10;
    }
    return 11;
  }

  private static int dependantObjectOrder(final DependantObject<?> dependantObject) {
    if (dependantObject instanceof KeyColumn) {
      return 1;
    }
    if (dependantObject instanceof BaseColumn<?>) {
      return 2;
    }
    if (dependantObject instanceof Index) {
      return 3;
    }
    if (dependantObject instanceof TableReference) {
      return 4;
    }
    if (dependantObject instanceof TableConstraint) {
      return 5;
    }
    if (dependantObject instanceof Trigger) {
      return 6;
    }
    return 7;
  }

  private NamedObjectComparators() {
    // Prevent instantiation
  }
}

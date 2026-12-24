/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;

import java.io.Serial;
import java.util.List;
import org.apache.commons.lang3.SerializationUtils;
import org.junit.jupiter.api.Test;
import schemacrawler.namedobject.AbstractNamedObjectWithAttributes;
import schemacrawler.namedobject.BuildableDatabaseObjectIndex;
import schemacrawler.namedobject.BuildableNamedObjectIndex;
import schemacrawler.namedobject.NamedObjectIndex;
import schemacrawler.namedobject.NamedObjectIndexes;
import schemacrawler.test.utility.crawl.LightTable;

public class NamedObjectSupportExtensionTest {

  private static final class ExtendedNamedObject extends AbstractNamedObjectWithAttributes {

    @Serial private static final long serialVersionUID = 1L;

    ExtendedNamedObject(final String name) {
      super(name);
    }
  }

  @Test
  public void publicAttributeBaseSupportsExternalSubclassesAndGenericIndexes() {
    final ExtendedNamedObject object = new ExtendedNamedObject("object");
    object.setAttribute("attribute", "value");
    final BuildableNamedObjectIndex<ExtendedNamedObject> mutable =
        NamedObjectIndexes.newBuildableNamedObjectIndex();
    mutable.add(object);
    final NamedObjectIndex<ExtendedNamedObject> index = mutable;
    assertThat(index.lookup(object.key()).orElseThrow(), sameInstance(object));
    final ExtendedNamedObject copy = SerializationUtils.clone(object);
    assertThat(copy.key(), is(object.key()));
    assertThat(copy.getAttribute("attribute"), is("value"));
  }

  @Test
  public void databaseIndexesAreUsableOutsideSupportPackage() {
    final LightTable namedObject = new LightTable("table");
    namedObject.setAttribute("attribute", "value");
    final BuildableDatabaseObjectIndex<LightTable> mutableIndex =
        NamedObjectIndexes.newBuildableDatabaseObjectIndex();
    final NamedObjectIndex<LightTable> index = mutableIndex;

    assertThat(mutableIndex.add(namedObject), is(true));
    assertThat(index.lookup(namedObject.key()).orElseThrow(), sameInstance(namedObject));
    assertThat(namedObject.getAttribute("attribute"), is("value"));
    assertThat(index.getObjects(), is(List.of(namedObject)));

    final LightTable clonedNamedObject = SerializationUtils.clone(namedObject);
    assertThat(clonedNamedObject.key(), is(namedObject.key()));
    assertThat(clonedNamedObject.getAttribute("attribute"), is("value"));
  }
}

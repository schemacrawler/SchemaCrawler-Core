/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.ermodel.utility;

import schemacrawler.ermodel.model.ERModel;
import schemacrawler.serialization.DeserializationPolicy;
import schemacrawler.serialization.ModelSerializer;

/** Reads and writes an ER model. */
public final class ERModelSerializer extends ModelSerializer<ERModel> {

  private static final DeserializationPolicy POLICY =
      DeserializationPolicy.allowing(
          "us\\.fatehi\\.utility\\.property\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.database\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.Multimap",
          "us\\.fatehi\\.utility\\.OptionalBoolean",
          "schemacrawler\\.(schema(crawler)?|crawl)\\.[A-Z].*",
          "schemacrawler\\.namedobject\\.[A-Z].*",
          "schemacrawler\\.ermodel\\.model\\.[A-Z].*",
          "schemacrawler\\.ermodel\\.implementation\\.[A-Z].*",
          "schemacrawler\\.ermodel\\.associations\\.[A-Z].*",
          "schemacrawler\\.utility\\.[A-Z].*",
          "schemacrawler\\.[A-Z].*");

  public ERModelSerializer() {
    super(ERModel.class, POLICY);
  }
}

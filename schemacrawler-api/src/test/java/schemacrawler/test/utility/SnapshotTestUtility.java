/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility;

import static java.nio.file.Files.deleteIfExists;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static us.fatehi.utility.IOUtility.createTempFilePath;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.Table;
import schemacrawler.serialization.snapshot.SnapshotFile;
import us.fatehi.utility.UtilityMarker;

@UtilityMarker
public final class SnapshotTestUtility {

  /** Saves a catalog to a snapshot file, loads it again, and compares the two. */
  public static void assertSnapshotRoundTrip(final Catalog catalog) throws IOException {
    final Path file = createTempFilePath("snapshot_round_trip", "ser");
    try {
      new SnapshotFile(file).save(catalog);
      final Catalog loaded = new SnapshotFile(file).load();

      assertThat(names(loaded.getSchemas().stream()), is(names(catalog.getSchemas().stream())));
      assertThat(
          names(loaded.getColumnDataTypes().stream()),
          is(names(catalog.getColumnDataTypes().stream())));
      assertThat(names(loaded.getTables().stream()), is(names(catalog.getTables().stream())));
      assertThat(
          names(loaded.getTables().stream().flatMap(SnapshotTestUtility::parts)),
          is(names(catalog.getTables().stream().flatMap(SnapshotTestUtility::parts))));
      assertThat(names(loaded.getRoutines().stream()), is(names(catalog.getRoutines().stream())));
      assertThat(names(loaded.getSequences().stream()), is(names(catalog.getSequences().stream())));
      assertThat(names(loaded.getSynonyms().stream()), is(names(catalog.getSynonyms().stream())));
    } finally {
      deleteIfExists(file);
    }
  }

  private static List<String> names(final Stream<? extends NamedObject> namedObjects) {
    return namedObjects.map(NamedObject::getFullName).sorted().toList();
  }

  private static Stream<NamedObject> parts(final Table table) {
    return Stream.of(
            table.getColumns(), table.getIndexes(), table.getForeignKeys(), table.getTriggers())
        .flatMap(parts -> parts.stream());
  }

  private SnapshotTestUtility() {
    // Utility class
  }
}

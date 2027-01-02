/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.file.Files.copy;
import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.move;
import static java.nio.file.Files.newInputStream;
import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;
import us.fatehi.utility.string.StringFormat;

/**
 * Adds a snapshot file to the folder. A temporary copy is checked, and then moved into place, so
 * that a snapshot is added complete or not at all.
 */
record SnapshotImport(SnapshotFolder folder) {

  private static final Logger LOGGER = Logger.getLogger(SnapshotImport.class.getName());

  SnapshotImport {
    requireNonNull(folder, "No snapshots folder provided");
  }

  SnapshotFile importFile(final Path file, final SnapshotName name) throws IOException {
    requireNonNull(file, "No snapshot file provided");
    requireNonNull(name, "No snapshot name provided");
    final Path target = folder.snapshotPath(name);
    final Path temporaryFile = folder.newTemporaryFile();
    folder.addSnapshot(() -> copyCheckAndMove(file, temporaryFile, target));
    return new SnapshotFile(target);
  }

  private void copyCheckAndMove(final Path file, final Path temporaryFile, final Path target) {
    try {
      try {
        try (final InputStream in = newInputStream(file)) {
          copy(in, temporaryFile);
        }
        LOGGER.log(Level.FINE, new StringFormat("Copied <%s> to <%s>", file, temporaryFile));
        validate(temporaryFile, file);
        // A move without options never replaces a file, unlike an atomic move
        move(temporaryFile, target);
      } finally {
        deleteIfExists(temporaryFile);
      }
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** Errors have to name the original file, since the copy is deleted. */
  private void validate(final Path copy, final Path original) throws IOException {
    try {
      new SnapshotFile(copy).validate();
    } catch (final SnapshotException e) {
      new SnapshotFile(original).validate();
      throw e;
    }
  }
}

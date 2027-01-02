/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.file.Files.move;
import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.IOUtility.isFileReadable;
import static us.fatehi.utility.Utility.requireNotBlank;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.SortedMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import us.fatehi.utility.string.StringFormat;

/**
 * Manages the named snapshots in one folder, which is {@code ~/.schemacrawler/snapshots} unless the
 * {@code SC_SNAPSHOTS_DIRECTORY} system property, or the {@code SCHCRWLR_SNAPSHOTS_DIRECTORY}
 * environment variable, names another. A failed operation leaves the folder as it was. Nothing is
 * cached, and the folder is not locked.
 */
public final class SnapshotManager {

  private static final Logger LOGGER = Logger.getLogger(SnapshotManager.class.getName());

  private final SnapshotFolder folder;

  /** Manages the snapshots in the configured folder. */
  public SnapshotManager() {
    folder = SnapshotFolder.fromConfiguration();
  }

  /**
   * Manages the snapshots in a folder.
   *
   * @param folder Snapshots folder, which does not need to exist
   */
  public SnapshotManager(final Path folder) {
    this.folder = new SnapshotFolder(folder);
  }

  /**
   * Checks that a new snapshot may have this name.
   *
   * @param name New name
   * @throws ExecutionRuntimeException If the name is not allowed, or is taken
   */
  public void checkNewName(final String name) {
    requireNotBlank(name, "No snapshot name provided");
    folder.requireAvailableName(new SnapshotName(name));
  }

  /**
   * Deletes a snapshot, without loading it.
   *
   * @param name Name of the snapshot
   */
  public void delete(final String name) {
    requireNotBlank(name, "No snapshot name provided");
    final Path file = requireSnapshot(name).path();
    try {
      Files.delete(file);
    } catch (final IOException e) {
      throw failure("delete snapshot <%s>".formatted(name), e);
    }
    LOGGER.log(Level.INFO, new StringFormat("Deleted snapshot <%s>", file));
  }

  /**
   * Finds a snapshot by its exact name.
   *
   * @param name Name of the snapshot
   * @return Snapshot, or empty if there is none with that name, or no name
   */
  public Optional<SnapshotFile> find(final String name) {
    return folder.findSnapshot(name);
  }

  /**
   * Copies a snapshot file into the folder, if it can be loaded. The original is not changed.
   *
   * @param file Snapshot file, which the caller trusts
   * @param name New name
   * @return Imported snapshot
   * @throws SnapshotException If the file cannot be loaded
   */
  public SnapshotFile importFile(final Path file, final String name) {
    requireNonNull(file, "No snapshot file provided");
    requireNotBlank(name, "No snapshot name provided");
    final SnapshotName newName = new SnapshotName(name);
    folder.requireAvailableName(newName);
    checkReadable(file);
    final SnapshotFile imported;
    try {
      imported = new SnapshotImport(folder).importFile(file, newName);
    } catch (final IOException e) {
      throw failure("import snapshot file <%s>".formatted(file), e);
    }
    LOGGER.log(Level.INFO, new StringFormat("Imported snapshot <%s>", imported.path()));
    return imported;
  }

  /**
   * Lists the snapshots, without loading them.
   *
   * @return Snapshots by name, which is empty if the folder is missing
   */
  public SortedMap<String, SnapshotFile> list() {
    try {
      return folder.listSnapshots();
    } catch (final IOException e) {
      throw failure("read the snapshots folder <%s>".formatted(folder.path()), e);
    }
  }

  /**
   * Renames a snapshot, without loading it.
   *
   * @param name Current name
   * @param newName New name
   * @return Renamed snapshot
   */
  public SnapshotFile rename(final String name, final String newName) {
    requireNotBlank(name, "No snapshot name provided");
    requireNotBlank(newName, "No new snapshot name provided");
    final Path source = requireSnapshot(name).path();
    final SnapshotName targetName = new SnapshotName(newName);
    folder.requireAvailableName(targetName);
    final Path target = folder.snapshotPath(targetName);
    try {
      move(source, target);
    } catch (final IOException e) {
      throw failure("rename snapshot <%s> to <%s>".formatted(name, newName), e);
    }
    LOGGER.log(Level.INFO, new StringFormat("Renamed snapshot <%s> to <%s>", source, target));
    return new SnapshotFile(target);
  }

  /**
   * Saves a catalog, replacing a snapshot that has exactly the same name.
   *
   * @param name Name of the snapshot
   * @param catalog Catalog to save
   * @return Saved snapshot
   */
  public SnapshotFile save(final String name, final Catalog catalog) {
    requireNotBlank(name, "No snapshot name provided");
    requireNonNull(catalog, "No catalog provided");
    final SnapshotName snapshotName = new SnapshotName(name);
    folder.requireSavableName(snapshotName);
    final SnapshotFile snapshot = new SnapshotFile(folder.snapshotPath(snapshotName));
    try {
      folder.addSnapshot(
          () -> {
            try {
              snapshot.save(catalog);
            } catch (final IOException e) {
              throw new UncheckedIOException(e);
            }
          });
    } catch (final IOException e) {
      throw failure("save snapshot <%s>".formatted(name), e);
    }
    LOGGER.log(Level.INFO, new StringFormat("Saved snapshot <%s>", snapshot.path()));
    return snapshot;
  }

  /**
   * Checks that a named snapshot can be used, by loading all of it.
   *
   * @param name Name of the snapshot
   * @return Snapshot
   * @throws SnapshotException If the snapshot cannot be loaded
   */
  public SnapshotFile validate(final String name) {
    requireNotBlank(name, "No snapshot name provided");
    final SnapshotFile snapshot = requireSnapshot(name);
    validate(snapshot);
    return snapshot;
  }

  /**
   * Checks that any snapshot file can be used, by loading all of it.
   *
   * @param file Snapshot file, which the caller trusts
   * @return Snapshot
   * @throws SnapshotException If the file cannot be loaded
   */
  public SnapshotFile validateFile(final Path file) {
    requireNonNull(file, "No snapshot file provided");
    checkReadable(file);
    final SnapshotFile snapshot = new SnapshotFile(file);
    validate(snapshot);
    return snapshot;
  }

  private void checkReadable(final Path file) {
    if (!isFileReadable(file)) {
      throw new ExecutionRuntimeException(
          "Cannot find or open the snapshot file <%s>, or it is empty".formatted(file));
    }
  }

  private ExecutionRuntimeException failure(final String action, final IOException e) {
    return new ExecutionRuntimeException(
        "Cannot %s: %s %s".formatted(action, e.getClass().getSimpleName(), e.getMessage()), e);
  }

  private SnapshotFile requireSnapshot(final String name) {
    return folder
        .findSnapshot(name)
        .orElseThrow(
            () ->
                new ExecutionRuntimeException(
                    "There is no snapshot named <%s>. Available snapshots: %s"
                        .formatted(name, String.join(", ", list().keySet()))));
  }

  private void validate(final SnapshotFile snapshot) {
    try {
      snapshot.validate();
    } catch (final IOException e) {
      throw failure("read snapshot file <%s>".formatted(snapshot), e);
    }
    LOGGER.log(Level.INFO, new StringFormat("Validated snapshot <%s>", snapshot.path()));
  }
}

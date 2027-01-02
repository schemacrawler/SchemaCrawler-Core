/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.file.Files.createDirectories;
import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.exists;
import static java.nio.file.Files.isRegularFile;
import static java.util.Objects.requireNonNull;
import static java.util.UUID.randomUUID;
import static us.fatehi.utility.IOUtility.getFileExtension;
import static us.fatehi.utility.Utility.isBlank;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import us.fatehi.utility.readconfig.ReadConfig;
import us.fatehi.utility.readconfig.SystemConfigBuilder;
import us.fatehi.utility.string.StringFormat;

/** The folder that holds the named snapshots. */
final class SnapshotFolder {

  private static final Logger LOGGER = Logger.getLogger(SnapshotFolder.class.getName());

  private static final String FOLDER_KEY = "SC_SNAPSHOTS_DIRECTORY";

  static SnapshotFolder fromConfiguration() {
    final ReadConfig config =
        SystemConfigBuilder.builder()
            .withSystemProperties()
            .withEnvironmentVariables()
            .withAlias(FOLDER_KEY, "SCHCRWLR_SNAPSHOTS_DIRECTORY")
            .build();
    return new SnapshotFolder(resolveLocation(config));
  }

  static Path resolveLocation(final ReadConfig config) {
    requireNonNull(config, "No configuration provided");

    final Path path;
    final String folder = config.getStringValue(FOLDER_KEY, "");
    if (isBlank(folder)) {
      path = Path.of(System.getProperty("user.home"), ".schemacrawler", "snapshots");
    } else {
      path = Path.of(folder);
    }
    return path;
  }

  private final Path path;

  SnapshotFolder(final Path path) {
    requireNonNull(path, "No snapshots folder provided");
    this.path = path.toAbsolutePath();
    LOGGER.log(Level.FINE, new StringFormat("Using snapshots folder <%s>", path));
  }

  /** Runs an action that adds a snapshot, and leaves no new folder behind if it fails. */
  void addSnapshot(final Runnable action) throws IOException {
    requireNonNull(action, "No action provided");
    final boolean isFolderNew = !exists(path);
    createDirectories(path);
    if (isFolderNew) {
      LOGGER.log(Level.INFO, new StringFormat("Created snapshots folder <%s>", path));
    }
    boolean isAdded = false;
    try {
      action.run();
      isAdded = true;
    } catch (final UncheckedIOException e) {
      throw e.getCause();
    } finally {
      if (isFolderNew && !isAdded) {
        deleteIfExists(path);
        LOGGER.log(
            Level.INFO,
            new StringFormat("Removed snapshots folder <%s>, since no snapshot was added", path));
      }
    }
  }

  /** Finds the snapshot with this exact name. */
  Optional<SnapshotFile> findSnapshot(final String name) {
    return Optional.ofNullable(name).map(listSnapshotsUnchecked()::get);
  }

  /** Every snapshot, by name. A missing folder has none. */
  SortedMap<String, SnapshotFile> listSnapshots() throws IOException {
    final SortedMap<String, SnapshotFile> snapshots = new TreeMap<>();
    if (!exists(path)) {
      return snapshots;
    }
    try (final Stream<Path> files = Files.list(path)) {
      for (final Path file : files.toList()) {
        final String fileName = file.getFileName().toString();
        if ("ser".equals(getFileExtension(fileName)) && isRegularFile(file)) {
          final String name = fileName.substring(0, fileName.length() - ".ser".length());
          if (!isBlank(name)) {
            snapshots.put(name, new SnapshotFile(file));
          }
        }
      }
    }
    LOGGER.log(Level.FINE, new StringFormat("Found %d snapshots in <%s>", snapshots.size(), path));
    return snapshots;
  }

  /** A new file in the folder, which is not listed as a snapshot. */
  Path newTemporaryFile() {
    return path.resolve("snapshot-%s.tmp".formatted(randomUUID()));
  }

  Path path() {
    return path;
  }

  /**
   * Checks the name for a new snapshot.
   *
   * @throws ExecutionRuntimeException If a snapshot has the name, ignoring case
   */
  void requireAvailableName(final SnapshotName name) {
    requireNotTaken(name, existing -> true);
  }

  /**
   * Checks the name to save under. A snapshot with exactly this name can be replaced.
   *
   * @throws ExecutionRuntimeException If a snapshot has the name in another case
   */
  void requireSavableName(final SnapshotName name) {
    requireNotTaken(name, existing -> !existing.equals(name.name()));
  }

  Path snapshotPath(final SnapshotName name) {
    requireNonNull(name, "No snapshot name provided");
    return path.resolve(name.fileName());
  }

  private SortedMap<String, SnapshotFile> listSnapshotsUnchecked() {
    try {
      return listSnapshots();
    } catch (final IOException e) {
      throw new ExecutionRuntimeException(
          "Cannot read the snapshots folder <%s>".formatted(path), e);
    }
  }

  private void requireNotTaken(final SnapshotName name, final Predicate<String> isOther) {
    listSnapshotsUnchecked().keySet().stream()
        .filter(existing -> name.isSameAs(existing) && isOther.test(existing))
        .findFirst()
        .ifPresent(
            existing -> {
              throw new ExecutionRuntimeException(
                  "A snapshot named <%s> already exists".formatted(existing));
            });
  }
}

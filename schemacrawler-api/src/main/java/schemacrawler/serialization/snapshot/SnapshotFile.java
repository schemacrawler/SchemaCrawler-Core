/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.newInputStream;
import static java.nio.file.Files.newOutputStream;
import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.util.Objects.requireNonNull;
import static java.util.UUID.randomUUID;
import static schemacrawler.schemacrawler.exceptions.ExceptionUtility.isStackOverflow;
import static us.fatehi.utility.IOUtility.replaceFile;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipException;
import schemacrawler.schema.Catalog;
import schemacrawler.serialization.CatalogModelSerializer;
import schemacrawler.serialization.ModelSerializer;
import us.fatehi.utility.string.StringFormat;

/** A catalog snapshot on disk, which is a serialized catalog compressed with gzip. */
public final class SnapshotFile {

  private static final Logger LOGGER = Logger.getLogger(SnapshotFile.class.getName());

  private final Path path;
  private final ModelSerializer<Catalog> serializer;

  public SnapshotFile(final Path path) {
    this.path = requireNonNull(path, "No snapshot file provided");
    serializer = new CatalogModelSerializer();
  }

  /**
   * Describes the snapshot, without loading the catalog.
   *
   * @return Snapshot information, or empty if the file does not have any that can be read
   * @throws IOException If the file cannot be opened or read
   */
  public Optional<SnapshotInfo> info() throws IOException {
    try (final InputStream file = newInputStream(path);
        final GzipHeaderInputStream in = new GzipHeaderInputStream(file)) {
      return SnapshotInfo.parse(in.header());
    } catch (final ZipException | EOFException e) {
      LOGGER.log(Level.FINE, e, new StringFormat("Cannot read the description of <%s>", path));
      return Optional.empty();
    }
  }

  /**
   * Loads the catalog, and verifies the checksum of the file.
   *
   * @return Catalog
   * @throws IOException If the file cannot be opened or read
   * @throws SnapshotException If the file is damaged, or is from an incompatible version, or the
   *     thread stack is too small
   */
  public Catalog load() throws IOException {
    try {
      // A damaged file must not reach deserialization, where it can cause any kind of
      // failure
      verifyChecksum();
      try (final InputStream file = newInputStream(path);
          final InputStream in = new GzipHeaderInputStream(file)) {
        final Catalog catalog = serializer.read(in);
        LOGGER.log(Level.INFO, new StringFormat("Deserialized catalog from <%s>", path));
        return catalog;
      } catch (final RuntimeException e) {
        if (isStackOverflow(e)) {
          throw SnapshotException.stackTooSmall(path, "loaded", e);
        }
        throw SnapshotException.incompatible(path, info(), e);
      }
    } catch (final ZipException | EOFException e) {
      throw SnapshotException.damaged(path, e);
    }
  }

  /**
   * Gets the location of the snapshot, which may not exist yet.
   *
   * @return Path, as it was provided
   */
  public Path path() {
    return path;
  }

  /**
   * Saves the catalog. The file is replaced only after the whole snapshot has been written.
   *
   * @param catalog Catalog to save
   * @throws IOException If the file cannot be written
   * @throws SnapshotException If the thread stack is too small
   */
  public void save(final Catalog catalog) throws IOException {
    requireNonNull(catalog, "No catalog provided");
    final String header = SnapshotInfo.of(catalog).toHeader();
    // Not created with createTempFile, which restricts the permissions of the
    // snapshot
    final Path temporaryFile = path.resolveSibling("snapshot-%s.tmp".formatted(randomUUID()));
    try {
      try (final OutputStream file = newOutputStream(temporaryFile, CREATE_NEW);
          final OutputStream out = new GzipHeaderOutputStream(file, header)) {
        serializer.write(catalog, out);
      }
      replaceFile(temporaryFile, path);
    } catch (final StackOverflowError e) {
      throw SnapshotException.stackTooSmall(path, "saved", e);
    } finally {
      deleteIfExists(temporaryFile);
    }
    LOGGER.log(Level.INFO, new StringFormat("Serialized catalog to <%s>", path));
  }

  @Override
  public String toString() {
    return path.toString();
  }

  /**
   * Checks that the snapshot can be used, by loading all of it. Nothing is changed.
   *
   * @throws IOException If the file cannot be opened or read
   * @throws SnapshotException If the file cannot be loaded
   */
  public void validate() throws IOException {
    load();
  }

  /** The checksum is at the end of the file, and is compared when the rest has been read. */
  private void verifyChecksum() throws IOException {
    try (final InputStream file = newInputStream(path);
        final InputStream in = new GzipHeaderInputStream(file)) {
      in.transferTo(OutputStream.nullOutputStream());
    }
  }
}

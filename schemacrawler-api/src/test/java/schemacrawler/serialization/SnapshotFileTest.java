/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.newInputStream;
import static java.nio.file.Files.newOutputStream;
import static java.nio.file.Files.readAllBytes;
import static java.nio.file.Files.write;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.ObjectStreamConstants;
import java.io.OutputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.Version;
import schemacrawler.test.utility.WithTestDatabase;

@WithTestDatabase
public class SnapshotFileTest {

  private static final String DAMAGED = "is damaged, or is not a snapshot";

  @TempDir private Path tempDir;
  private static Catalog catalog;

  // Injected connections are not returned to the pool, so the catalog is loaded only once
  @BeforeAll
  public static void loadCatalog(final Connection connection) {
    catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  private SnapshotFile snapshot;

  @BeforeEach
  public void saveSnapshot() throws IOException {
    snapshot = new SnapshotFile(tempDir.resolve("snapshot.ser"));
    snapshot.save(catalog);
  }

  @Test
  @DisplayName("A saved snapshot is loaded, and is described without loading it")
  public void saveAndLoad() throws IOException {
    final Catalog loaded = snapshot.load();
    assertThat(loaded.getTables().size(), is(catalog.getTables().size()));

    final SnapshotInfo info = snapshot.info().orElseThrow();
    assertThat(info.title(), is(emptyString()));
    assertThat(info.crawlTimestamp(), is(catalog.getCrawlInfo().getCrawlTimestampInstant()));
    assertThat(
        info.schemaCrawlerVersion(),
        is(catalog.getCrawlInfo().getSchemaCrawlerVersion().getProductVersion()));
    assertThat(
        info.databaseProduct(), is(catalog.getCrawlInfo().getDatabaseVersion().getProductName()));
    assertThat(
        info.databaseVersion(),
        is(catalog.getCrawlInfo().getDatabaseVersion().getProductVersion()));
    assertThat(info.schemaCount(), is(catalog.getSchemas().size()));
    assertThat(info.tableCount(), is(catalog.getTables().size()));
    assertThat(info.routineCount(), is(catalog.getRoutines().size()));
    // An in-memory database does not identify a server with high confidence
    assertThat(info.serverFingerprint(), is(emptyString()));
  }

  @Test
  @DisplayName("Saving again gives the same bytes")
  public void sameBytes() throws IOException {
    final SnapshotFile again = new SnapshotFile(tempDir.resolve("again.ser"));
    again.save(catalog);

    assertThat(Arrays.equals(readAllBytes(snapshot.path()), readAllBytes(again.path())), is(true));
  }

  @Test
  @DisplayName("Another tool can decompress a snapshot")
  public void decompress() throws IOException {
    try (final InputStream in = new GZIPInputStream(newInputStream(snapshot.path()))) {
      final Catalog loaded = new CatalogModelSerializer().read(in);
      assertThat(loaded.getTables().size(), is(catalog.getTables().size()));
    }
  }

  @Test
  @DisplayName("The connection URL is not anywhere in the file")
  public void noConnectionUrl() throws IOException {
    assertThat(catalog.getJdbcDriverInfo().getConnectionUrl(), containsString("jdbc:hsqldb:"));

    assertThat(
        new String(readAllBytes(snapshot.path()), ISO_8859_1), not(containsString("jdbc:hsqldb:")));
    try (final InputStream in = new GZIPInputStream(newInputStream(snapshot.path()))) {
      assertThat(new String(in.readAllBytes(), ISO_8859_1), not(containsString("jdbc:hsqldb:")));
    }
    assertThat(snapshot.load().getJdbcDriverInfo().getConnectionUrl(), is(emptyString()));
  }

  @Test
  @DisplayName("The database user name is not anywhere in the file")
  public void noUserName() throws Exception {
    final String userName = "DISTINCTIVE_USER_NAME";
    final SnapshotFile userSnapshot = new SnapshotFile(tempDir.resolve("user.ser"));
    try (final Connection connection =
        DriverManager.getConnection("jdbc:hsqldb:mem:snapshot-user", userName, "")) {
      assertThat(connection.getMetaData().getUserName(), is(userName));
      userSnapshot.save(getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel));
    }

    try (final InputStream in = new GZIPInputStream(newInputStream(userSnapshot.path()))) {
      assertThat(
          new String(in.readAllBytes(), ISO_8859_1).toUpperCase(), not(containsString(userName)));
    }
  }

  @Test
  @DisplayName("A long title is cut in the description, and kept in the catalog")
  public void longTitle(final Connection connection) throws IOException {
    final String title = "x".repeat(1500);
    final SnapshotFile titled = saveWithTitle(connection, title);

    assertThat(titled.info().orElseThrow().title(), is("x".repeat(100)));
    assertThat(titled.load().getCrawlInfo().getTitle(), is(title));
  }

  @Test
  @DisplayName("A title keeps its line breaks")
  public void multiLineTitle(final Connection connection) throws IOException {
    final SnapshotFile titled = saveWithTitle(connection, "First\nsecond\r\n\tthird \\ title");

    assertThat(titled.info().orElseThrow().title(), is("First\nsecond\r\n\tthird \\ title"));
  }

  @Test
  @DisplayName("A blank title is left out")
  public void blankTitle(final Connection connection) throws IOException {
    final SnapshotFile titled = saveWithTitle(connection, "   ");

    try (final GzipHeaderInputStream in =
        new GzipHeaderInputStream(newInputStream(titled.path()))) {
      assertThat(in.header(), not(containsString("title=")));
    }
  }

  @Test
  @DisplayName("A snapshot without a readable description still loads")
  public void noDescription() throws IOException {
    final Path file = tempDir.resolve("plain.ser");
    try (final OutputStream out = new GZIPOutputStream(newOutputStream(file))) {
      new CatalogModelSerializer().write(catalog, out);
    }
    final Path unreadable = tempDir.resolve("unreadable.ser");
    try (final OutputStream out =
        new GzipHeaderOutputStream(newOutputStream(unreadable), "format=99")) {
      new CatalogModelSerializer().write(catalog, out);
    }

    for (final Path path : new Path[] {file, unreadable}) {
      assertThat(new SnapshotFile(path).info(), is(Optional.empty()));
      assertThat(new SnapshotFile(path).load().getTables().size(), is(catalog.getTables().size()));
    }
  }

  @Test
  @DisplayName("Empty, cut and text files are damaged")
  public void notSnapshots() throws IOException {
    final byte[] bytes = readAllBytes(snapshot.path());

    assertDamaged(new byte[0]);
    assertDamaged("not a snapshot".getBytes(UTF_8));
    assertDamaged(Arrays.copyOf(bytes, bytes.length / 2));
    assertDamaged(Arrays.copyOf(bytes, bytes.length - 4));
  }

  @Test
  @DisplayName("A changed bit in the compressed body is detected")
  public void changedBits() throws IOException {
    final byte[] bytes = readAllBytes(snapshot.path());
    // Skip the gzip header. The last bits of the body may only be padding.
    final int start = 12 + (bytes[10] & 0xff | (bytes[11] & 0xff) << 8);
    final int end = bytes.length - 10;
    final int count = 400;

    for (int i = 0; i < count; i++) {
      final int position = start + (int) ((long) (end - start) * i / count);
      final byte[] damaged = bytes.clone();
      damaged[position] ^= (byte) (1 << i % 8);

      assertDamaged(damaged);
    }
  }

  @Test
  @DisplayName("An incompatible snapshot names the version that created it")
  public void incompatible() throws IOException {
    final SnapshotInfo info =
        new SnapshotInfo("", Instant.now(), "18.1.0", "HSQL", "2.7", "", 0, 0, 0);

    final String message =
        loadFailure(
            saveOtherObject(
                new GzipHeaderOutputStream(
                    newOutputStream(tempDir.resolve("other.ser")), info.toHeader())));

    assertThat(
        message,
        containsString(
            "cannot be read by SchemaCrawler %s. It was created by SchemaCrawler 18.1.0."
                .formatted(Version.version().getProductVersion())));
    assertThat(message, containsString("Create the snapshot again"));
  }

  @Test
  @DisplayName("An incompatible snapshot without a description names only the running version")
  public void incompatibleWithoutDescription() throws IOException {
    final String message =
        loadFailure(
            saveOtherObject(new GZIPOutputStream(newOutputStream(tempDir.resolve("other.ser")))));

    assertThat(
        message,
        containsString(
            "cannot be read by SchemaCrawler %s. Create the snapshot again"
                .formatted(Version.version().getProductVersion())));
  }

  @Test
  @Disabled("Known gap: the array length limit does not bound the memory that many arrays use")
  @DisplayName("Many forged arrays in a tiny file do not run out of memory")
  public void manyForgedArrays() throws IOException {
    final Path file = tempDir.resolve("forged.ser");
    // Each array is just under the limit, and is allocated before the next one is read
    try (final DataOutputStream out =
        new DataOutputStream(new GZIPOutputStream(newOutputStream(file)))) {
      out.writeShort(ObjectStreamConstants.STREAM_MAGIC);
      out.writeShort(ObjectStreamConstants.STREAM_VERSION);
      out.writeByte(ObjectStreamConstants.TC_ARRAY);
      out.writeByte(ObjectStreamConstants.TC_CLASSDESC);
      out.writeUTF(Object[].class.getName());
      out.writeLong(ObjectStreamClass.lookup(Object[].class).getSerialVersionUID());
      out.writeByte(ObjectStreamConstants.SC_SERIALIZABLE);
      out.writeShort(0); // No fields
      out.writeByte(ObjectStreamConstants.TC_ENDBLOCKDATA);
      out.writeByte(ObjectStreamConstants.TC_NULL); // No superclass
      out.writeInt(4_999_999);
      // The first element of each array is another array, of the class described above
      for (int i = 1; i < 2_000; i++) {
        out.writeByte(ObjectStreamConstants.TC_ARRAY);
        out.writeByte(ObjectStreamConstants.TC_REFERENCE);
        out.writeInt(ObjectStreamConstants.baseWireHandle);
        out.writeInt(4_999_999);
      }
    }

    loadFailure(file);
  }

  private void assertDamaged(final byte[] bytes) throws IOException {
    final Path file = write(tempDir.resolve("damaged.ser"), bytes);

    final String message = loadFailure(file);

    assertThat(message, containsString("damaged.ser"));
    assertThat(message, containsString(DAMAGED));
  }

  private String loadFailure(final Path file) {
    return assertThrows(SnapshotException.class, () -> new SnapshotFile(file).load()).getMessage();
  }

  /** Writes an undamaged file that does not hold a catalog. */
  private Path saveOtherObject(final OutputStream out) throws IOException {
    try (final ObjectOutputStream objectOut = new ObjectOutputStream(out)) {
      objectOut.writeObject("not a catalog");
    }
    return tempDir.resolve("other.ser");
  }

  private SnapshotFile saveWithTitle(final Connection connection, final String title)
      throws IOException {
    final SnapshotFile titled = new SnapshotFile(tempDir.resolve("titled.ser"));
    titled.save(
        getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withTitle(title)));
    return titled;
  }
}

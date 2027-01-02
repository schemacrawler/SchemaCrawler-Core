/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.list;
import static java.nio.file.Files.newInputStream;
import static java.nio.file.Files.newOutputStream;
import static java.nio.file.Files.readAllBytes;
import static java.nio.file.Files.write;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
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
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.Version;
import schemacrawler.serialization.CatalogModelSerializer;
import schemacrawler.test.utility.WithTestDatabase;

@WithTestDatabase
public class SnapshotFileTest {

  private static final String DAMAGED = "is damaged, or is not a snapshot";

  private static Catalog catalog;

  // Injected connections are not returned to the pool, so the catalog is loaded
  // only once
  @BeforeAll
  public static void loadCatalog(final Connection connection) {
    catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  @TempDir private Path tempDir;

  private SnapshotFile snapshot;

  @Test
  @DisplayName("Loading without enough stack says to use a larger one")
  public void loadWithSmallStack() throws Exception {
    final SnapshotFile deep = new SnapshotFile(tempDir.resolve("deep.ser"));
    final Table table = catalog.getTables().iterator().next();
    addDeepAttribute(table);
    try {
      saveWithLargeStack(deep, catalog);
    } finally {
      table.removeAttribute("deep");
    }

    final String message = loadFailure(deep.path());

    assertThat(message, containsString("deep.ser"));
    assertThat(message, containsString("-Xss"));
    assertThat(message, not(containsString("Create the snapshot again")));
  }

  @Test
  @DisplayName("Saving without enough stack says to use a larger one, and keeps the previous file")
  public void saveWithSmallStack() throws IOException {
    final byte[] previous = readAllBytes(snapshot.path());
    final Table table = catalog.getTables().iterator().next();
    addDeepAttribute(table);
    try {
      final SnapshotException exception =
          assertThrows(SnapshotException.class, () -> snapshot.save(catalog));
      assertThat(exception.getMessage(), containsString("-Xss"));
    } finally {
      table.removeAttribute("deep");
    }

    assertThat(Arrays.equals(readAllBytes(snapshot.path()), previous), is(true));
    try (final Stream<Path> files = list(tempDir)) {
      assertThat(files.toList(), contains(snapshot.path()));
    }
  }

  @Test
  @DisplayName("A blank header is not written at all")
  public void blankHeader() throws IOException {
    final Path file = tempDir.resolve("blank.ser");
    new GzipHeaderOutputStream(newOutputStream(file), "  ").close();

    // The flags byte says that there is no extra field
    assertThat(readAllBytes(file)[3], is((byte) 0));
    try (final GzipHeaderInputStream in = new GzipHeaderInputStream(newInputStream(file))) {
      assertThat(in.header(), is(emptyString()));
      assertThat(in.readAllBytes().length, is(0));
    }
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
  @DisplayName("The message for an incompatible snapshot names a class that is not permitted")
  public void classNotPermitted() throws IOException {
    final Path file = tempDir.resolve("other.ser");
    try (final ObjectOutputStream out =
        new ObjectOutputStream(new GZIPOutputStream(newOutputStream(file)))) {
      out.writeObject(new int[1]);
    }

    assertThat(loadFailure(file), containsString("Reason: [I; Class is not permitted"));
  }

  @Test
  @DisplayName("A class name from the file is cleaned before it is shown")
  public void craftedClassName() throws IOException {
    final Path file = tempDir.resolve("crafted-class.ser");
    try (final DataOutputStream out =
        new DataOutputStream(new GZIPOutputStream(newOutputStream(file)))) {
      out.writeShort(ObjectStreamConstants.STREAM_MAGIC);
      out.writeShort(ObjectStreamConstants.STREAM_VERSION);
      out.writeByte(ObjectStreamConstants.TC_OBJECT);
      out.writeByte(ObjectStreamConstants.TC_CLASSDESC);
      out.writeUTF("x\u001b[2J\n\u202eFAKE");
      out.writeLong(0);
      out.writeByte(ObjectStreamConstants.SC_SERIALIZABLE);
      out.writeShort(0); // No fields
      out.writeByte(ObjectStreamConstants.TC_ENDBLOCKDATA);
      out.writeByte(ObjectStreamConstants.TC_NULL);
    }

    assertThat(loadFailure(file), containsString("Reason: x [2J\n FAKE; Class is not permitted"));
  }

  @Test
  @DisplayName("A crafted description is cleaned when it is read")
  public void craftedDescription() throws IOException {
    final Optional<SnapshotInfo> info =
        describe(
            "format=1\ncrawled=2026-01-01T00:00:00Z\ntitle=a\\u0007\\u202e\\n\\tb\n"
                + "schemacrawler=1\\u001b\\u202e\\n"
                + "x".repeat(500));

    assertThat(info.orElseThrow().title(), is("a\n\tb"));
    assertThat(info.orElseThrow().schemaCrawlerVersion(), is("1" + " " + "x".repeat(98)));
    assertThat(describe("format=1\ncrawled=2026-01-01T00:00:00Z\ntables=-1"), is(Optional.empty()));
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
  @DisplayName("A failed save keeps the previous snapshot, and leaves no other file")
  public void failedSave() throws IOException {
    final byte[] previous = readAllBytes(snapshot.path());
    final Table table = catalog.getTables().iterator().next();
    table.setAttribute("unreadable", new int[1]);
    try {
      final UncheckedIOException exception =
          assertThrows(UncheckedIOException.class, () -> snapshot.save(catalog));
      assertThat(exception.getMessage(), containsString("[I"));
      assertThrows(
          UncheckedIOException.class,
          () -> new SnapshotFile(tempDir.resolve("first.ser")).save(catalog));
    } finally {
      table.removeAttribute("unreadable");
    }

    assertThat(Arrays.equals(readAllBytes(snapshot.path()), previous), is(true));
    try (final Stream<Path> files = list(tempDir)) {
      assertThat(files.toList(), contains(snapshot.path()));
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
  @DisplayName("A long title is cut in the description, and kept in the catalog")
  public void longTitle(final Connection connection) throws IOException {
    final String title = "x".repeat(1500);
    final SnapshotFile titled = saveWithTitle(connection, title);

    assertThat(titled.info().orElseThrow().title(), is("x".repeat(100)));
    assertThat(titled.load().getCrawlInfo().getTitle(), is(title));
  }

  @Test
  @DisplayName("A subfield that is longer than the extra field is damage")
  public void malformedHeader() throws IOException {
    final byte[] bytes = readAllBytes(snapshot.path());
    // The second byte of the length of the subfield
    bytes[15]++;

    assertDamaged(bytes);
    assertThat(new SnapshotFile(tempDir.resolve("damaged.ser")).info(), is(Optional.empty()));
  }

  @Test
  @Disabled("Known gap: the array length limit does not bound the memory that many arrays use")
  @DisplayName("Many forged arrays in a tiny file do not run out of memory")
  public void manyForgedArrays() throws IOException {
    final Path file = tempDir.resolve("forged.ser");
    // Each array is just under the limit, and is allocated before the next one is
    // read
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
      // The first element of each array is another array, of the class described
      // above
      for (int i = 1; i < 2_000; i++) {
        out.writeByte(ObjectStreamConstants.TC_ARRAY);
        out.writeByte(ObjectStreamConstants.TC_REFERENCE);
        out.writeInt(ObjectStreamConstants.baseWireHandle);
        out.writeInt(4_999_999);
      }
    }

    loadFailure(file);
  }

  @Test
  @DisplayName("Control and formatting characters are removed from a title")
  public void unprintableTitle(final Connection connection) throws IOException {
    final SnapshotFile titled = saveWithTitle(connection, "a\u001b[2Jb\u202ec\rd");

    assertThat(titled.load().getCrawlInfo().getTitle(), is("a[2Jbcd"));
  }

  @Test
  @DisplayName("A title keeps its line breaks")
  public void multiLineTitle(final Connection connection) throws IOException {
    final SnapshotFile titled = saveWithTitle(connection, "First\nsecond\r\n\tthird \\ title");

    assertThat(titled.info().orElseThrow().title(), is("First\nsecond\r\n\tthird \\ title"));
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
  @DisplayName("Privileges are not saved in a snapshot")
  public void noPrivileges() throws Exception {
    final SnapshotFile privileged = new SnapshotFile(tempDir.resolve("privileges.ser"));
    try (final Connection connection =
            DriverManager.getConnection("jdbc:hsqldb:mem:snapshot-privileges", "SA", "");
        final Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE PRIVILEGED (ID INT, NAME VARCHAR(20))");
      statement.execute("CREATE VIEW PRIVILEGED_VIEW AS SELECT ID FROM PRIVILEGED");
      statement.execute("GRANT SELECT ON PRIVILEGED TO PUBLIC");
      statement.execute("GRANT SELECT ON PRIVILEGED_VIEW TO PUBLIC");
      statement.execute("GRANT UPDATE (NAME) ON PRIVILEGED TO PUBLIC");
      final Catalog crawled =
          getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
      assertThat(privilegeCount(crawled), is(greaterThan(0)));
      privileged.save(crawled);
    }

    final Catalog loaded = privileged.load();

    assertThat(privilegeCount(loaded), is(0));
    for (final Table table : loaded.getTables()) {
      assertThat(table.lookupPrivilege("SELECT"), is(Optional.empty()));
      for (final Column column : table.getColumns()) {
        assertThat(column.lookupPrivilege("UPDATE"), is(Optional.empty()));
      }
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
  @DisplayName("Saving again gives the same bytes")
  public void sameBytes() throws IOException {
    final SnapshotFile again = new SnapshotFile(tempDir.resolve("again.ser"));
    again.save(catalog);

    assertThat(Arrays.equals(readAllBytes(snapshot.path()), readAllBytes(again.path())), is(true));
  }

  @Test
  @DisplayName("Validating accepts a good snapshot, and changes nothing")
  public void validate() throws IOException {
    final byte[] previous = readAllBytes(snapshot.path());

    snapshot.validate();

    assertThat(Arrays.equals(readAllBytes(snapshot.path()), previous), is(true));
    try (final Stream<Path> files = list(tempDir)) {
      assertThat(files.toList(), contains(snapshot.path()));
    }
  }

  @Test
  @DisplayName("Validating rejects damaged, incompatible and other files")
  public void validateFailures() throws IOException {
    final byte[] bytes = readAllBytes(snapshot.path());
    final Path cut = write(tempDir.resolve("cut.ser"), Arrays.copyOf(bytes, bytes.length / 2));
    final Path text = write(tempDir.resolve("text.ser"), "not a snapshot".getBytes(UTF_8));
    final Path other =
        saveOtherObject(new GZIPOutputStream(newOutputStream(tempDir.resolve("other.ser"))));

    assertThat(validationFailure(cut), containsString(DAMAGED));
    assertThat(validationFailure(text), containsString(DAMAGED));
    assertThat(validationFailure(other), containsString("cannot be read by SchemaCrawler"));
  }

  @Test
  @DisplayName("A saved snapshot is loaded, and is described without loading it")
  public void saveAndLoad() throws IOException {
    final Catalog loaded = snapshot.load();
    assertThat(loaded.getTables().size(), is(catalog.getTables().size()));
    assertThat(catalog.getJdbcDriverInfo().getDriverProperties(), is(not(empty())));
    assertThat(loaded.getJdbcDriverInfo().getDriverProperties(), is(empty()));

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

  @BeforeEach
  public void saveSnapshot() throws IOException {
    snapshot = new SnapshotFile(tempDir.resolve("snapshot.ser"));
    snapshot.save(catalog);
  }

  private void assertDamaged(final byte[] bytes) throws IOException {
    final Path file = write(tempDir.resolve("damaged.ser"), bytes);

    final String message = loadFailure(file);

    assertThat(message, containsString("damaged.ser"));
    assertThat(message, containsString(DAMAGED));
  }

  /** Adds an attribute that is too deep to serialize with a thread stack of the default size. */
  private static void addDeepAttribute(final Table table) {
    List<Object> list = new ArrayList<>();
    for (int i = 0; i < 100_000; i++) {
      final List<Object> outer = new ArrayList<>();
      outer.add(list);
      list = outer;
    }
    table.setAttribute("deep", list);
  }

  private static void saveWithLargeStack(final SnapshotFile snapshotFile, final Catalog catalog)
      throws InterruptedException {
    final AtomicReference<Throwable> failure = new AtomicReference<>();
    final Thread thread =
        new Thread(
            null,
            () -> {
              try {
                snapshotFile.save(catalog);
              } catch (final Throwable e) {
                failure.set(e);
              }
            },
            "large-stack",
            512L * 1024 * 1024);
    thread.start();
    thread.join();
    assertThat(failure.get(), is(nullValue()));
  }

  private Optional<SnapshotInfo> describe(final String header) throws IOException {
    final Path file = tempDir.resolve("crafted.ser");
    new GzipHeaderOutputStream(newOutputStream(file), header).close();
    return new SnapshotFile(file).info();
  }

  private String loadFailure(final Path file) {
    return assertThrows(SnapshotException.class, () -> new SnapshotFile(file).load()).getMessage();
  }

  private int privilegeCount(final Catalog catalog) {
    int count = 0;
    for (final Table table : catalog.getTables()) {
      count += table.getPrivileges().size();
      for (final Column column : table.getColumns()) {
        count += column.getPrivileges().size();
      }
    }
    return count;
  }

  private String validationFailure(final Path file) {
    return assertThrows(SnapshotException.class, () -> new SnapshotFile(file).validate())
        .getMessage();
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

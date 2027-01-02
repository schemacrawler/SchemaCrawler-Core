/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.copy;
import static java.nio.file.Files.createDirectories;
import static java.nio.file.Files.exists;
import static java.nio.file.Files.readAllBytes;
import static java.nio.file.Files.writeString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.readconfig.ReadConfig;

@WithTestDatabase
public class SnapshotManagerTest {

  /** Prints the configured folder, in a process that has its own environment. */
  public static final class PrintSnapshotsFolder {
    public static void main(final String[] args) {
      System.out.print(SnapshotFolder.fromConfiguration().path());
    }
  }

  private static Catalog catalog;

  @BeforeAll
  public static void loadCatalog(final Connection connection) {
    catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  @TempDir private Path tempDir;

  private Path folder;
  private SnapshotManager manager;
  private Path source;

  @BeforeEach
  public void createSource() throws IOException {
    folder = tempDir.resolve("snapshots");
    manager = new SnapshotManager(folder);
    source = tempDir.resolve("source.ser");
    new SnapshotFile(source).save(catalog);
  }

  @Test
  @DisplayName("A missing folder has no snapshots, and reading does not create it")
  public void missingFolder() {
    assertThat(manager.list().keySet(), is(empty()));
    assertThat(manager.find("orders").isPresent(), is(false));
    assertThat(exists(folder), is(false));
  }

  @Test
  @DisplayName("Only .ser files are listed, by name")
  public void listSnapshots() throws IOException {
    createDirectories(folder);
    copy(source, folder.resolve("b.ser"));
    copy(source, folder.resolve("a.ser"));
    copy(source, folder.resolve("snapshot-1.tmp"));
    copy(source, folder.resolve("notes.txt"));
    createDirectories(folder.resolve("directory.ser"));

    assertThat(manager.list().keySet(), contains("a", "b"));
  }

  @Test
  @DisplayName("A saved snapshot is found, replaced under the same name, and validated")
  public void save() throws IOException {
    manager.save("orders", catalog);
    manager.save("orders", catalog);

    assertThat(manager.list().keySet(), contains("orders"));
    manager.validate("orders");
    assertThat(fileNames(), contains("orders.ser"));
  }

  @Test
  @DisplayName("An imported snapshot is an exact copy, and the original is kept")
  public void importFile() throws IOException {
    final SnapshotFile imported = manager.importFile(source, "orders");

    assertThat(imported.path(), is(folder.resolve("orders.ser")));
    assertThat(readAllBytes(imported.path()), is(readAllBytes(source)));
    assertThat(exists(source), is(true));
    assertThat(fileNames(), contains("orders.ser"));
  }

  @Test
  @DisplayName("A file that cannot be used is not imported, and no folder is left")
  public void importBadFile() throws IOException {
    final Path bad = writeString(tempDir.resolve("bad.ser"), "not a snapshot", UTF_8);

    final SnapshotException exception =
        assertThrows(SnapshotException.class, () -> manager.importFile(bad, "orders"));

    assertThat(exception.getMessage(), containsString(bad.toString()));
    assertThat(exists(folder), is(false));
    assertFails(() -> manager.importFile(tempDir.resolve("none.ser"), "orders"), "Cannot find");
    assertThat(exists(folder), is(false));
  }

  @Test
  @DisplayName("Renaming and deleting work on a damaged snapshot")
  public void renameAndDelete() throws IOException {
    createDirectories(folder);
    writeString(folder.resolve("my db.ser"), "damaged", UTF_8);

    manager.rename("my db", "orders");
    assertThat(fileNames(), contains("orders.ser"));

    manager.delete("orders");
    assertThat(fileNames(), is(empty()));
  }

  @Test
  @DisplayName("Names that are not allowed are rejected, and nothing changes")
  public void namesNotAllowed() throws IOException {
    manager.importFile(source, "a23456789012345678901234");

    for (final String name :
        new String[] {
          "ab",
          "Orders",
          "orders-2",
          "orders.ser",
          "../orders",
          "_orders",
          "nul",
          "con",
          "com1",
          "lpt9",
          "a".repeat(25),
          "ordérs"
        }) {
      assertAll(
          () -> assertFails(() -> manager.checkNewName(name), "is not allowed"),
          () -> assertFails(() -> manager.importFile(source, name), "is not allowed"),
          () -> assertFails(() -> manager.save(name, catalog), "is not allowed"),
          () ->
              assertFails(
                  () -> manager.rename("a23456789012345678901234", name), "is not allowed"));
    }
    assertThat(fileNames(), contains("a23456789012345678901234.ser"));
  }

  @Test
  @DisplayName("A name that differs only in case from another is taken")
  public void nameTaken() throws IOException {
    createDirectories(folder);
    copy(source, folder.resolve("Orders.ser"));
    manager.importFile(source, "other");

    assertAll(
        () -> assertFails(() -> manager.checkNewName("orders"), "<Orders> already exists"),
        () -> assertFails(() -> manager.importFile(source, "orders"), "already exists"),
        () -> assertFails(() -> manager.save("orders", catalog), "already exists"),
        () -> assertFails(() -> manager.rename("other", "orders"), "already exists"),
        () -> assertFails(() -> manager.rename("other", "other"), "already exists"));
    assertThat(fileNames(), contains("Orders.ser", "other.ser"));
  }

  @Test
  @DisplayName("An unknown name lists the available snapshots, and reaches nothing outside")
  public void unknownName() {
    manager.importFile(source, "orders");

    assertAll(
        () -> assertFails(() -> manager.validate("sales"), "Available snapshots: orders"),
        () -> assertFails(() -> manager.delete("../source"), "There is no snapshot"),
        () -> assertFails(() -> manager.rename("../source", "sales"), "There is no snapshot"));
    assertThat(exists(source), is(true));
  }

  @Test
  @DisplayName("Missing arguments are rejected before anything is read or changed")
  public void missingArguments() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> new SnapshotManager((Path) null)),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.checkNewName(null)),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.delete(null)),
        () -> assertThrows(NullPointerException.class, () -> manager.importFile(null, "orders")),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.importFile(source, null)),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.rename(null, "orders")),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.rename("orders", null)),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.save(null, catalog)),
        () -> assertThrows(NullPointerException.class, () -> manager.save("orders", null)),
        () -> assertThrows(IllegalArgumentException.class, () -> manager.validate((String) null)),
        () -> assertThrows(NullPointerException.class, () -> manager.validateFile(null)));
    assertThat(exists(folder), is(false));
  }

  @Test
  @DisplayName("Blank names are rejected before anything is read or changed")
  public void blankNames() {
    assertThat(manager.find(null).isPresent(), is(false));
    assertThat(manager.find(" ").isPresent(), is(false));
    for (final String blank : new String[] {"", "  "}) {
      assertAll(
          () -> assertThrows(IllegalArgumentException.class, () -> manager.checkNewName(blank)),
          () -> assertThrows(IllegalArgumentException.class, () -> manager.delete(blank)),
          () ->
              assertThrows(IllegalArgumentException.class, () -> manager.importFile(source, blank)),
          () -> assertThrows(IllegalArgumentException.class, () -> manager.rename(blank, "orders")),
          () -> assertThrows(IllegalArgumentException.class, () -> manager.rename("orders", blank)),
          () -> assertThrows(IllegalArgumentException.class, () -> manager.save(blank, catalog)),
          () -> assertThrows(IllegalArgumentException.class, () -> manager.validate(blank)));
    }
    assertThat(exists(folder), is(false));
  }

  @Test
  @DisplayName("A name of three characters is allowed")
  public void shortestName() {
    manager.importFile(source, "a_1");

    assertThat(manager.find("a_1").isPresent(), is(true));
  }

  @Test
  @DisplayName("The folder setting is used, unless it is blank")
  public void folderSetting() {
    final Path defaultFolder =
        Path.of(System.getProperty("user.home"), ".schemacrawler", "snapshots").toAbsolutePath();

    assertThat(SnapshotFolder.resolveLocation(config(Map.of())), is(defaultFolder));
    assertThat(
        SnapshotFolder.resolveLocation(config(Map.of("SC_SNAPSHOTS_DIRECTORY", "  "))),
        is(defaultFolder));
    assertThat(
        SnapshotFolder.resolveLocation(config(Map.of("SC_SNAPSHOTS_DIRECTORY", "elsewhere"))),
        is(Path.of("elsewhere")));
  }

  @Test
  @DisplayName("The system property comes before the environment variable")
  public void folderFromSystem() throws Exception {
    final Path fromEnvironment = tempDir.resolve("from-environment");
    final Path fromProperty = tempDir.resolve("from-property");

    assertThat(configuredFolder(fromEnvironment), is(fromEnvironment.toString()));
    assertThat(
        configuredFolder(fromEnvironment, "-DSC_SNAPSHOTS_DIRECTORY=" + fromProperty),
        is(fromProperty.toString()));
  }

  private void assertFails(final Runnable operation, final String message) {
    final ExecutionRuntimeException exception =
        assertThrows(ExecutionRuntimeException.class, operation::run);
    assertThat(exception.getMessage(), containsString(message));
  }

  private ReadConfig config(final Map<String, String> values) {
    return new ReadConfig() {
      @Override
      public boolean containsKey(final String key) {
        return values.containsKey(key);
      }

      @Override
      public String getStringValue(final String key, final String defaultValue) {
        return values.getOrDefault(key, defaultValue).strip();
      }
    };
  }

  private String configuredFolder(final Path environmentValue, final String... javaOptions)
      throws Exception {
    final List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.addAll(List.of(javaOptions));
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add(PrintSnapshotsFolder.class.getName());
    final ProcessBuilder processBuilder = new ProcessBuilder(command);
    processBuilder.redirectError(ProcessBuilder.Redirect.INHERIT);
    processBuilder.environment().put("SCHCRWLR_SNAPSHOTS_DIRECTORY", environmentValue.toString());

    final Process process = processBuilder.start();
    final String output = new String(process.getInputStream().readAllBytes(), UTF_8);
    assertThat(process.waitFor(), is(0));
    return output.strip();
  }

  private List<String> fileNames() throws IOException {
    try (final Stream<Path> files = Files.list(folder)) {
      return files.map(file -> file.getFileName().toString()).sorted().toList();
    }
  }
}

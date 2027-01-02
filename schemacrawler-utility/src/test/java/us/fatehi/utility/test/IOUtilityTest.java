/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.test;

import static java.nio.file.Files.exists;
import static java.nio.file.Files.readString;
import static java.nio.file.Files.writeString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.io.TempDir;
import us.fatehi.utility.IOUtility;
import us.fatehi.utility.logging.LoggingConfig;

@TestInstance(Lifecycle.PER_CLASS)
public class IOUtilityTest {

  @Test
  public void classpathResourceAvailable() throws IOException {
    final String classpathResource = "/test-resource.txt";
    assertThat(IOUtility.locateResource(classpathResource), is(not(nullValue())));
    assertThat(
        IOUtility.locateResource(classpathResource).toExternalForm(), endsWith(classpathResource));
  }

  @Test
  public void createTempFilePath() throws IOException {
    final Path tempFilePath = IOUtility.createTempFilePath("stem", "ext");
    assertThat(tempFilePath.getFileName().toString(), startsWith("stem"));
    assertThat(tempFilePath.getFileName().toString(), endsWith("ext"));
  }

  @BeforeAll
  public void disableLogging() throws Exception {
    // Turn off logging
    new LoggingConfig();
  }

  @Test
  public void fileExtension_path() {
    assertThat(IOUtility.getFileExtension((Path) null), is(""));
    assertThat(IOUtility.getFileExtension(Path.of("")), is(""));
    // assertThat(IOUtility.getFileExtension(Paths.get(" ")), is(""));
    assertThat(IOUtility.getFileExtension(Path.of(".")), is(""));
    assertThat(IOUtility.getFileExtension(Path.of("abc")), is(""));
    assertThat(IOUtility.getFileExtension(Path.of("abc.")), is(""));

    // assertThat(IOUtility.getFileExtension(Paths.get("abc. ")), is(" "));
    assertThat(IOUtility.getFileExtension(Path.of("abc.xyz")), is("xyz"));
    assertThat(IOUtility.getFileExtension(Path.of(".xyz")), is("xyz"));
  }

  @Test
  public void fileExtension_string() {
    assertThat(IOUtility.getFileExtension((String) null), is(""));
    assertThat(IOUtility.getFileExtension(""), is(""));
    assertThat(IOUtility.getFileExtension("  "), is(""));
    assertThat(IOUtility.getFileExtension("."), is(""));
    assertThat(IOUtility.getFileExtension("abc"), is(""));
    assertThat(IOUtility.getFileExtension("abc."), is(""));

    assertThat(IOUtility.getFileExtension("abc. "), is(" "));
    assertThat(IOUtility.getFileExtension("abc.xyz"), is("xyz"));
    assertThat(IOUtility.getFileExtension(".xyz"), is("xyz"));
  }

  @Test
  public void fileReadable() throws IOException {
    assertThat(IOUtility.isFileReadable(null), is(false));
    // ("." is not a file, but a directory)
    assertThat(IOUtility.isFileReadable(Path.of(".")), is(false));

    final Path tempFile = Files.createTempFile("sc", ".dat");
    // (empty file)
    assertThat(IOUtility.isFileReadable(tempFile), is(false));
    // File is not readable
    assertThat(IOUtility.isFileReadable(tempFile.resolve("no-file")), is(false));

    Files.write(tempFile, new byte[] {65});
    assertThat(IOUtility.isFileReadable(tempFile), is(true));
  }

  @Test
  public void fileWritable() throws IOException {
    assertThat(IOUtility.isFileWritable(null), is(false));
    // ("." is not a file, but a directory)
    assertThat(IOUtility.isFileWritable(Path.of(".")), is(false));

    final Path tempFile = IOUtility.createTempFilePath("", ".dat");
    Files.write(tempFile, new byte[] {65});
    assertThat(IOUtility.isFileWritable(tempFile), is(true));

    // Parent path is not a directory
    assertThat(IOUtility.isFileWritable(tempFile.resolve("badfile")), is(false));
    // Parent path does not exist
    assertThat(IOUtility.isFileWritable(tempFile.getParent().resolve("baddir/badfile")), is(false));
  }

  @Test
  public void noClasspathResource() {
    assertThat(IOUtility.locateResource("no_resource"), is(nullValue()));
    assertThat(IOUtility.locateResource(null), is(nullValue()));
  }

  @Test
  public void readFully() throws IOException {
    assertThat(IOUtility.readFully((Reader) null), is(""));

    final Reader reader = mock(Reader.class);
    doThrow(new IOException("Exception using a mocked reader"))
        .when(reader)
        .read(any(), anyInt(), anyInt());

    assertThat(IOUtility.readFully(reader), is(""));
  }

  @Test
  public void readResourceFully() throws IOException {
    assertThat(IOUtility.readResourceFully("no-resouce"), is(""));
    assertThat(IOUtility.readResourceFully("/test-resource.txt"), startsWith("hello, world"));
  }

  @Test
  public void sanitizeFilePath() throws IOException {
    final Path parentPath = Files.createTempDirectory("sc-parent");

    final Path filePath = IOUtility.sanitizeFilePath(parentPath, "nested/output.txt");
    assertThat(filePath, is(parentPath.resolve("nested/output.txt").normalize().toAbsolutePath()));

    assertThrows(IllegalArgumentException.class, () -> IOUtility.sanitizeFilePath(parentPath, " "));
    assertThrows(
        UncheckedIOException.class, () -> IOUtility.sanitizeFilePath(parentPath, "../outside.txt"));
  }

  @Test
  public void replaceFile(@TempDir final Path tempDir) throws IOException {
    final Path source = writeString(tempDir.resolve("source"), "new");
    final Path target = writeString(tempDir.resolve("target"), "old");

    IOUtility.replaceFile(source, target);

    assertThat(readString(target), is("new"));
    assertThat(exists(source), is(false));
  }
}

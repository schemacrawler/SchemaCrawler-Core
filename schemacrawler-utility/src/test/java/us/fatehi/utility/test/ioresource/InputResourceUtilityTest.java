/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.test.ioresource;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;

import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import us.fatehi.utility.ioresource.ClasspathInputResource;
import us.fatehi.utility.ioresource.FileInputResource;
import us.fatehi.utility.ioresource.InputResource;
import us.fatehi.utility.ioresource.InputResourceUtility;

public class InputResourceUtilityTest {

  @Test
  public void badArgs() {
    assertThat(InputResourceUtility.createInputResource("bad-resource").isPresent(), is(false));
  }

  @Test
  public void classpath() {
    final InputResource inputResource =
        InputResourceUtility.createInputResource("/test-resource.txt").get();
    assertThat(inputResource, is(instanceOf(ClasspathInputResource.class)));
    assertThat(inputResource.getDescription(), endsWith("/test-resource.txt"));
  }

  @Test
  public void file() throws IOException {
    final Path fileResource = Files.createTempFile("sc", ".txt");
    Files.write(fileResource, "hello, world".getBytes(UTF_8));

    final InputResource inputResource =
        InputResourceUtility.createInputResource(fileResource.toString()).get();
    assertThat(inputResource, is(instanceOf(FileInputResource.class)));
    assertThat(inputResource.getDescription(), is(fileResource.toString()));
  }

  @Test
  public void nullArgs() {
    assertThat(InputResourceUtility.createInputResource(null).isPresent(), is(false));
  }

  @Test
  public void outputWriterForConsole() throws IOException {
    final PrintStream systemOut = System.out;
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    try {
      System.setOut(new PrintStream(out, true, UTF_8));
      try (final BufferedWriter writer = InputResourceUtility.openOutputWriter(null)) {
        writer.write("h\u00e9llo");
      }
    } finally {
      System.setOut(systemOut);
    }

    assertThat(out.toString(UTF_8), is("h\u00e9llo"));
  }

  @Test
  public void outputWriterForFile() throws IOException {
    final Path file = Files.createTempFile("sc", ".txt");
    Files.writeString(file, "old contents, which are longer than the new ones");

    try (final BufferedWriter writer = InputResourceUtility.openOutputWriter(file)) {
      writer.write("h\u00e9llo");
    }

    assertThat(Files.readString(file, UTF_8), is("h\u00e9llo"));
  }

  @Test
  public void inputStreamForConsole() throws IOException {
    final InputStream systemIn = System.in;
    final ByteArrayInputStream in = new ByteArrayInputStream("hello".getBytes(UTF_8));
    try {
      System.setIn(in);
      try (final InputStream inputStream = InputResourceUtility.openInputStream(null)) {
        assertThat(new String(inputStream.readAllBytes(), UTF_8), is("hello"));
      }
    } finally {
      System.setIn(systemIn);
    }
  }

  @Test
  public void inputStreamForFile() throws IOException {
    final Path file = Files.createTempFile("sc", ".txt");
    Files.writeString(file, "hello");

    try (final InputStream inputStream = InputResourceUtility.openInputStream(file)) {
      assertThat(new String(inputStream.readAllBytes(), UTF_8), is("hello"));
    }
  }
}

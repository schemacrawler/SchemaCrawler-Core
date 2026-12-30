/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.ioresource;

import static java.nio.charset.StandardCharsets.UTF_8;
import static us.fatehi.utility.Utility.isBlank;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import us.fatehi.utility.string.StringFormat;

public class InputResourceUtility {

  private static final Logger LOGGER = Logger.getLogger(InputResourceUtility.class.getName());

  /**
   * Creates an input resource from the classpath, or from the file system. If neither are found,
   * returns an empty input resource.
   *
   * @param inputResourceName Name of input resource.
   * @return Input resource
   */
  public static Optional<InputResource> createInputResource(final String inputResourceName) {
    InputResource inputResource = null;
    if (!isBlank(inputResourceName)) {
      try {
        LOGGER.log(Level.FINE, new StringFormat("Attempting to read file <%s>", inputResourceName));
        final Path filePath = Path.of(inputResourceName);
        inputResource = new FileInputResource(filePath);
      } catch (final Exception e) {
        // No-op
      }
      try {
        if (inputResource == null) {
          LOGGER.log(
              Level.FINE,
              new StringFormat("Attempting to read classpath resource <%s>", inputResourceName));
          inputResource = new ClasspathInputResource(inputResourceName);
        }
      } catch (final Exception e) {
        // No-op
      }
      if (inputResource == null) {
        LOGGER.log(
            Level.INFO,
            new StringFormat("Could not locate input resource <%s>", inputResourceName));
      }
    }
    return Optional.ofNullable(inputResource);
  }

  /**
   * Opens a stream of bytes from a file, or from the console. The caller decides the encoding.
   *
   * @param inputFile File to read, or null for the console
   * @return Input stream, which does not close the console when closed
   * @throws IOException If the file cannot be opened
   */
  public static InputStream openInputStream(final Path inputFile) throws IOException {
    final InputResource inputResource =
        inputFile == null ? new ConsoleInputResource() : new FileInputResource(inputFile);
    return inputResource.openNewInputStream();
  }

  /**
   * Opens a UTF-8 writer for a file, replacing any existing one, or for the console.
   *
   * @param outputFile File to write, or null for the console
   * @return Writer, which does not close the console when closed
   * @throws IOException If the file cannot be opened
   */
  public static BufferedWriter openOutputWriter(final Path outputFile) throws IOException {
    final OutputResource outputResource =
        outputFile == null ? new ConsoleOutputResource() : new FileOutputResource(outputFile);
    return outputResource.openNewOutputWriter(UTF_8, false);
  }

  private InputResourceUtility() {
    // Prevent instantiation
  }
}

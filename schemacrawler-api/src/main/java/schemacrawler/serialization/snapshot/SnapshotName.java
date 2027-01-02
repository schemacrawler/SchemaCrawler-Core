/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static us.fatehi.utility.Utility.requireNotBlank;

import java.util.regex.Pattern;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;

/** A name that a new snapshot may have. Existing snapshots may have other names. */
record SnapshotName(String name) {

  private static final int MIN_LENGTH = 3;
  private static final int MAX_LENGTH = 24;
  private static final Pattern NEW_NAME =
      Pattern.compile("[a-z0-9][a-z0-9_]{%d,%d}".formatted(MIN_LENGTH - 1, MAX_LENGTH - 1));

  // Some versions of Windows treat these as devices, even with a file extension
  private static final Pattern DEVICE_NAME = Pattern.compile("con|prn|aux|nul|(com|lpt)[0-9]");

  SnapshotName {
    requireNotBlank(name, "No snapshot name provided");
    if (!NEW_NAME.matcher(name).matches()) {
      throw new ExecutionRuntimeException(
          ("Snapshot name <%s> is not allowed. Use %d to %d lowercase letters, digits and"
                  + " _, starting with a letter or digit")
              .formatted(name, MIN_LENGTH, MAX_LENGTH));
    }
    if (DEVICE_NAME.matcher(name).matches()) {
      throw new ExecutionRuntimeException(
          "Snapshot name <%s> is not allowed, since Windows reserves it".formatted(name));
    }
  }

  String fileName() {
    return name + ".ser";
  }

  /** Names that differ only in case are the same file on Windows and macOS. */
  boolean isSameAs(final String existingName) {
    requireNotBlank(existingName, "No existing name provided");
    return name.equalsIgnoreCase(existingName);
  }
}

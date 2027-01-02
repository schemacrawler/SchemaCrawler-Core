/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import java.io.Serial;
import java.nio.file.Path;
import java.util.Optional;
import schemacrawler.schemacrawler.Version;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;

/** A snapshot file was found, but cannot be used. */
public final class SnapshotException extends ExecutionRuntimeException {

  @Serial private static final long serialVersionUID = 1L;

  static SnapshotException damaged(final Path file, final Throwable cause) {
    return new SnapshotException(
        "Snapshot <%s> is damaged, or is not a snapshot".formatted(file), cause);
  }

  static SnapshotException incompatible(
      final Path file, final Optional<SnapshotInfo> info, final Throwable cause) {
    final String createdBy =
        info.map(SnapshotInfo::schemaCrawlerVersion)
            .filter(version -> !version.isBlank())
            .map(" It was created by SchemaCrawler %s."::formatted)
            .orElse("");
    return new SnapshotException(
        "Snapshot <%s> cannot be read by SchemaCrawler %s.%s Create the snapshot again. Reason: %s"
            .formatted(file, Version.version().getProductVersion(), createdBy, reason(cause)),
        cause);
  }

  static SnapshotException stackTooSmall(
      final Path file, final String action, final Throwable cause) {
    return new SnapshotException(
        ("Snapshot <%s> cannot be %s, since the Java thread stack is too small."
                + " Run Java with a larger thread stack, using the -Xss option, such as -Xss16m")
            .formatted(file, action),
        cause);
  }

  private static String reason(final Throwable cause) {
    final Throwable reason = cause.getCause() == null ? cause : cause.getCause();
    return reason.getMessage() == null ? reason.getClass().getSimpleName() : reason.getMessage();
  }

  private SnapshotException(final String message, final Throwable cause) {
    super(message, cause);
  }
}

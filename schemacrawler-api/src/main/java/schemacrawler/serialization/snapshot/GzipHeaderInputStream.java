/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization.snapshot;

import static java.nio.charset.StandardCharsets.UTF_8;
import static schemacrawler.serialization.snapshot.GzipHeaderOutputStream.BUFFER_SIZE;
import static schemacrawler.serialization.snapshot.GzipHeaderOutputStream.FLAG_EXTRA;
import static schemacrawler.serialization.snapshot.GzipHeaderOutputStream.SUBFIELD_HEADER;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipException;

/**
 * Decompresses a gzip file, and provides the "SC" subfield in the extra field of the header. See
 * RFC 1952. The subfield is available without decompressing the file.
 */
final class GzipHeaderInputStream extends FilterInputStream {

  private static final int SUBFIELD_ID = 'S' << 8 | 'C';
  // Fixed header, length of the extra field, and the longest extra field
  private static final int MAX_HEADER_LENGTH = 10 + 2 + 0xFFFF;

  private static int readLength(final DataInputStream data) throws IOException {
    return data.readUnsignedByte() | data.readUnsignedByte() << 8;
  }

  private final String header;

  GzipHeaderInputStream(final InputStream source) throws IOException {
    super(new BufferedInputStream(source, BUFFER_SIZE));
    in.mark(MAX_HEADER_LENGTH);
    header = readHeader(new DataInputStream(in));
    in.reset();
    // The buffer size given to GZIPInputStream is for compressed input only, and
    // each read
    // inflates just the bytes asked for. Deserialization often asks for only a few
    // bytes, so
    // buffer the decompressed output too.
    in = new BufferedInputStream(new GZIPInputStream(in, BUFFER_SIZE), BUFFER_SIZE);
  }

  /** The text of the subfield, which is empty if there is none. */
  String header() {
    return header;
  }

  private String readHeader(final DataInputStream data) throws IOException {
    if (data.readUnsignedShort() != 0x1f8b) {
      throw new ZipException("Not in GZIP format");
    }
    data.readUnsignedByte(); // Compression method
    final int flags = data.readUnsignedByte();
    data.skipNBytes(6); // Time, compression level and operating system
    int remaining = (flags & FLAG_EXTRA) == 0 ? 0 : readLength(data);
    while (remaining >= SUBFIELD_HEADER) {
      final int id = data.readUnsignedShort();
      final int length = readLength(data);
      remaining -= SUBFIELD_HEADER;
      if (length > remaining) {
        throw new ZipException("Subfield is longer than the extra field");
      }
      if (id == SUBFIELD_ID) {
        return new String(data.readNBytes(length), UTF_8);
      }
      data.skipNBytes(length);
      remaining -= length;
    }
    return "";
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static java.nio.charset.StandardCharsets.UTF_8;
import static us.fatehi.utility.Utility.isBlank;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Writes a gzip file with a "SC" subfield in the extra field of the header. See RFC 1952. The Java
 * class for gzip files cannot write an extra field.
 */
final class GzipHeaderOutputStream extends DeflaterOutputStream {

  static final int BUFFER_SIZE = 8192;
  static final int FLAG_EXTRA = 0x04;
  static final int SUBFIELD_HEADER = 4;
  static final int MAX_LENGTH = 0xFFFF - SUBFIELD_HEADER;

  private final CRC32 checksum = new CRC32();
  private boolean finished;

  GzipHeaderOutputStream(final OutputStream out, final String header) throws IOException {
    super(out, new Deflater(Deflater.DEFAULT_COMPRESSION, true), BUFFER_SIZE);
    writeHeader(out, header);
  }

  @Override
  public void close() throws IOException {
    try {
      super.close();
    } finally {
      def.end();
    }
  }

  @Override
  public void finish() throws IOException {
    if (finished) {
      return;
    }
    finished = true;
    super.finish();
    writeNumber(checksum.getValue(), 4);
    writeNumber(def.getBytesRead(), 4);
  }

  @Override
  public void write(final byte[] bytes, final int offset, final int length) throws IOException {
    super.write(bytes, offset, length);
    checksum.update(bytes, offset, length);
  }

  private void writeHeader(final OutputStream out, final String header) throws IOException {
    final byte[] content;
    if (isBlank(header)) {
      content = new byte[0];
    } else {
      content = header.getBytes(UTF_8);
    }
    if (content.length > 0 && content.length > MAX_LENGTH) {
      def.end();
      throw new IllegalArgumentException("Gzip header is too long");
    }
    out.write(new byte[] {0x1f, (byte) 0x8b, Deflater.DEFLATED, FLAG_EXTRA, 0, 0, 0, 0, 0, -1});
    writeNumber(content.length + SUBFIELD_HEADER, 2);
    out.write('S');
    out.write('C');
    writeNumber(content.length, 2);
    out.write(content);
  }

  /** Numbers in gzip files have the least significant byte first. */
  private void writeNumber(final long value, final int size) throws IOException {
    for (int i = 0; i < size; i++) {
      out.write((int) (value >>> 8 * i));
    }
  }
}

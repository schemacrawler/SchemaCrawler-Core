/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Encodes a name for use in an IRI in the IRI-safe form of R2RML (section 7.3), which the W3C
 * Direct Mapping uses: every character outside the {@code iunreserved} production of RFC 3987 is
 * percent-encoded as UTF-8 octets. This is stricter than {@link SegmentEncoder}, which keeps
 * characters such as {@code !$&'()*+,;=:@} that are legal in a path segment. No Unicode
 * normalization is applied; names are encoded as stored.
 */
public final class IriSafeEncoder implements NameEncoder {

  private static final String HEX = "0123456789ABCDEF";

  /**
   * Percent-encodes every character of a name that is not in the {@code iunreserved} production.
   * Unpaired surrogates become the replacement character before they are encoded.
   *
   * @param name Name to encode
   * @return Encoded name, empty for null
   */
  @Override
  public String apply(final String name) {
    if (name == null) {
      return "";
    }
    final StringBuilder buffer = new StringBuilder(name.length() + 16);
    int index = 0;
    while (index < name.length()) {
      final int codePoint = name.codePointAt(index);
      index += Character.charCount(codePoint);
      if (isUnreserved(codePoint)) {
        buffer.appendCodePoint(codePoint);
      } else {
        final int toEncode =
            Character.isSurrogate((char) codePoint) && codePoint < 0x10000 ? 0xFFFD : codePoint;
        for (final byte b : new String(Character.toChars(toEncode)).getBytes(UTF_8)) {
          buffer.append('%').append(HEX.charAt(b >> 4 & 0xF)).append(HEX.charAt(b & 0xF));
        }
      }
    }
    return buffer.toString();
  }

  /** The {@code ucschar} production of RFC 3987. */
  private boolean isUcschar(final int codePoint) {
    if (codePoint >= 0xA0 && codePoint <= 0xD7FF
        || codePoint >= 0xF900 && codePoint <= 0xFDCF
        || codePoint >= 0xFDF0 && codePoint <= 0xFFEF) {
      return true;
    }
    if (codePoint >= 0x10000 && codePoint <= 0xDFFFD) {
      // Each plane ends with the two noncharacters U+xFFFE and U+xFFFF
      return (codePoint & 0xFFFF) < 0xFFFE;
    }
    return codePoint >= 0xE1000 && codePoint <= 0xEFFFD && (codePoint & 0xFFFF) < 0xFFFE;
  }

  private boolean isUnreserved(final int codePoint) {
    if (codePoint < 0x80) {
      return codePoint >= 'a' && codePoint <= 'z'
          || codePoint >= 'A' && codePoint <= 'Z'
          || codePoint >= '0' && codePoint <= '9'
          || codePoint == '-'
          || codePoint == '.'
          || codePoint == '_'
          || codePoint == '~';
    }
    return isUcschar(codePoint);
  }
}

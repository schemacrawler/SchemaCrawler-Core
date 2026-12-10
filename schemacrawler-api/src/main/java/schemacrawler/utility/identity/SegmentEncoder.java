/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.utility.identity;

import static java.nio.charset.StandardCharsets.UTF_8;

import us.fatehi.utility.UtilityMarker;

/**
 * Encodes a name as one path segment of an IRI, following RFC 3987. Non-ASCII characters that an
 * IRI path segment may contain are kept as they are, and everything else that is not legal is
 * percent-encoded as UTF-8.
 */
@UtilityMarker
public final class SegmentEncoder {

  private static final String ASCII_ALLOWED = "-._~!$&'()*+,;=:@";

  /**
   * Encodes a name as one path segment. The characters {@code / ? # %}, ASCII characters that are
   * not legal in a path segment, controls, whitespace, invisible formatting characters, characters
   * outside the RFC 3987 {@code ucschar} ranges and unpaired surrogates are percent-encoded.
   *
   * @param name Name to encode
   * @return Encoded segment, empty for null
   */
  public static String encode(final String name) {
    if (name == null) {
      return "";
    }
    final StringBuilder buffer = new StringBuilder(name.length() + 16);
    int index = 0;
    while (index < name.length()) {
      final int codePoint = name.codePointAt(index);
      index += Character.charCount(codePoint);
      if (isKept(codePoint)) {
        buffer.appendCodePoint(codePoint);
      } else {
        percentEncode(buffer, codePoint);
      }
    }
    return buffer.toString();
  }

  private static boolean isKept(final int codePoint) {
    if (codePoint < 0x80) {
      return codePoint >= 'a' && codePoint <= 'z'
          || codePoint >= 'A' && codePoint <= 'Z'
          || codePoint >= '0' && codePoint <= '9'
          || ASCII_ALLOWED.indexOf(codePoint) >= 0;
    }
    if (!isUcschar(codePoint)) {
      return false;
    }
    return switch (Character.getType(codePoint)) {
      case Character.SPACE_SEPARATOR,
          Character.LINE_SEPARATOR,
          Character.PARAGRAPH_SEPARATOR,
          Character.CONTROL,
          Character.FORMAT ->
          false;
      default -> true;
    };
  }

  /** Checks the {@code ucschar} ranges of RFC 3987. */
  private static boolean isUcschar(final int codePoint) {
    if ((codePoint >= 0xA0 && codePoint <= 0xD7FF)
        || (codePoint >= 0xF900 && codePoint <= 0xFDCF)) {
      return true;
    }
    if (codePoint >= 0xFDF0 && codePoint <= 0xFFEF) {
      return true;
    }
    if (codePoint >= 0x10000 && codePoint <= 0xDFFFD) {
      // Each plane ends with two noncharacters, U+xFFFE and U+xFFFF
      return (codePoint & 0xFFFF) < 0xFFFE;
    }
    return codePoint >= 0xE1000 && codePoint <= 0xEFFFD && (codePoint & 0xFFFF) < 0xFFFE;
  }

  private static void percentEncode(final StringBuilder buffer, final int codePoint) {
    final int toEncode =
        Character.isSurrogate((char) codePoint) && codePoint < 0x10000 ? 0xFFFD : codePoint;
    final byte[] bytes = new String(Character.toChars(toEncode)).getBytes(UTF_8);
    for (final byte b : bytes) {
      buffer.append('%').append("%02X".formatted(b & 0xFF));
    }
  }

  private SegmentEncoder() {
    // Prevent instantiation
  }
}

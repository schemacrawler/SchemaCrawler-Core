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
 * Encodes a name as one segment of a {@code dbcatalog} URN, as section 5 of the specification says.
 * The characters {@code A-Z a-z 0-9 - . _ ~} are kept, and every other byte of the UTF-8 form of
 * the name is written as {@code %} and two uppercase hexadecimal digits, so the result is ASCII.
 * The names {@code .} and {@code ..} are written in full, since software may read them as path
 * steps. A name {@code *} is written as {@code %2A}, so it never equals the placeholder.
 */
public final class SegmentEncoder implements NameEncoder {

  /**
   * Checks that a name is well-formed Unicode, so that it has an encoding. A name with an unpaired
   * surrogate is not.
   *
   * @param name Name to check, may be null
   * @return True if the name is null or well-formed
   */
  public static boolean isWellFormed(final String name) {
    if (name == null) {
      return true;
    }
    int index = 0;
    while (index < name.length()) {
      final char character = name.charAt(index);
      if (Character.isHighSurrogate(character)) {
        if (index + 1 >= name.length() || !Character.isLowSurrogate(name.charAt(index + 1))) {
          return false;
        }
        index++;
      } else if (Character.isLowSurrogate(character)) {
        return false;
      }
      index++;
    }
    return true;
  }

  /**
   * Encodes a name as one segment.
   *
   * @param name Name to encode, which must be well-formed
   * @return Encoded segment, empty for null
   * @throws IllegalArgumentException If the name has an unpaired surrogate
   */
  @Override
  public String apply(final String name) {
    if (name == null) {
      return "";
    }
    if (!isWellFormed(name)) {
      throw new IllegalArgumentException("The name is not well-formed Unicode");
    }
    final StringBuilder buffer = new StringBuilder(name.length() + 16);
    for (final byte b : name.getBytes(UTF_8)) {
      final int value = b & 0xFF;
      if (isUnreserved(value)) {
        buffer.append((char) value);
      } else {
        buffer.append('%').append("%02X".formatted(value));
      }
    }
    final String encoded = buffer.toString();
    return switch (encoded) {
      case "." -> "%2E";
      case ".." -> "%2E%2E";
      default -> encoded;
    };
  }

  private boolean isUnreserved(final int value) {
    return value >= 'a' && value <= 'z'
        || value >= 'A' && value <= 'Z'
        || value >= '0' && value <= '9'
        || value == '-'
        || value == '.'
        || value == '_'
        || value == '~';
  }
}

/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.net.URISyntaxException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.utility.identity.SegmentEncoder;

public class SegmentEncoderTest {

  private static final SegmentEncoder ENCODER = new SegmentEncoder();

  @Test
  @DisplayName("Keeps only the unreserved characters")
  public void unreservedCharacters() {
    assertThat(ENCODER.apply("BOOKS"), is("BOOKS"));
    assertThat(ENCODER.apply("aZ09-._~"), is("aZ09-._~"));
    assertThat(ENCODER.apply("_id"), is("_id"));
    assertThat(ENCODER.apply("a.b"), is("a.b"));
    assertThat(ENCODER.apply("..."), is("..."));
  }

  @Test
  @DisplayName("Encodes every other ASCII character in uppercase hexadecimal")
  public void asciiCharacters() {
    assertThat(ENCODER.apply("order details"), is("order%20details"));
    assertThat(ENCODER.apply(" padded "), is("%20padded%20"));
    assertThat(ENCODER.apply("a/b"), is("a%2Fb"));
    assertThat(ENCODER.apply("a:b"), is("a%3Ab"));
    assertThat(ENCODER.apply("100%?#"), is("100%25%3F%23"));
    assertThat(ENCODER.apply("ORDER$ITEMS"), is("ORDER%24ITEMS"));
    assertThat(ENCODER.apply("PRICE@2"), is("PRICE%402"));
    assertThat(ENCODER.apply("a+b"), is("a%2Bb"));
    assertThat(ENCODER.apply("\"quoted\""), is("%22quoted%22"));
    assertThat(ENCODER.apply("[x]"), is("%5Bx%5D"));
    assertThat(ENCODER.apply("a\tb\nc"), is("a%09b%0Ac"));
  }

  @Test
  @DisplayName("Encodes non-ASCII characters as UTF-8 bytes")
  public void nonAsciiCharacters() {
    assertThat(ENCODER.apply("\u6CE8\u6587"), is("%E6%B3%A8%E6%96%87"));
    assertThat(ENCODER.apply("caf\u00E9"), is("caf%C3%A9"));
    assertThat(ENCODER.apply("a\u202Eb\u00A0c"), is("a%E2%80%AEb%C2%A0c"));
    assertThat(ENCODER.apply("a\uE000b"), is("a%EE%80%80b"));
    assertThat(ENCODER.apply(new String(Character.toChars(0x1F600))), is("%F0%9F%98%80"));
  }

  @Test
  @DisplayName("Names that are encoded in full")
  public void namesEncodedInFull() {
    assertThat(ENCODER.apply("_"), is("_"));
    assertThat(ENCODER.apply("*"), is("%2A"));
    assertThat(ENCODER.apply("."), is("%2E"));
    assertThat(ENCODER.apply(".."), is("%2E%2E"));
    assertThat(ENCODER.apply("__"), is("__"));
  }

  @Test
  @DisplayName("Does not apply Unicode normalization")
  public void noNormalization() {
    assertThat(ENCODER.apply("e\u0301"), is("e%CC%81"));
    assertThat(ENCODER.apply("\u00E9"), is("%C3%A9"));
  }

  @Test
  @DisplayName("Rejects a name that is not well-formed Unicode")
  public void unpairedSurrogates() {
    for (final String name : new String[] {"\uD800", "\uDC00", "a\uD800", "\uDC00b"}) {
      assertThat(SegmentEncoder.isWellFormed(name), is(false));
      assertThrows(IllegalArgumentException.class, () -> ENCODER.apply(name));
    }
    assertThat(SegmentEncoder.isWellFormed(null), is(true));
    assertThat(SegmentEncoder.isWellFormed("a\uD83D\uDE00b"), is(true));
  }

  @Test
  @DisplayName("Encodes null as empty")
  public void nullName() {
    assertThat(ENCODER.apply(null), is(""));
  }

  @Test
  @DisplayName("Every encoded code point gives an ASCII, valid URI")
  public void everyResultParses() throws URISyntaxException {
    for (int codePoint = 0; codePoint <= 0x10FFFF; codePoint++) {
      if (codePoint >= 0xD800 && codePoint <= 0xDFFF) {
        continue;
      }
      final String name = "a" + new String(Character.toChars(codePoint)) + "b";
      final String encoded = ENCODER.apply(name);
      assertThat(encoded.matches("[A-Za-z0-9._~%-]+"), is(true));
      // Throws if the encoder lets through anything that java.net.URI rejects
      final URI uri = new URI("urn:dbcatalog:v0:*:table:" + encoded);
      assertThat(uri.isOpaque() && uri.getRawFragment() == null, is(true));
    }
  }
}

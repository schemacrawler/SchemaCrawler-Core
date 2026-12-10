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

import java.net.URI;
import java.net.URISyntaxException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.utility.identity.SegmentEncoder;

public class SegmentEncoderTest {

  @Test
  @DisplayName("Encodes ASCII characters that are not legal in a path segment")
  public void asciiCharacters() {
    assertThat(SegmentEncoder.encode("BOOKS"), is("BOOKS"));
    assertThat(
        SegmentEncoder.encode("PUBLIC.BOOKS.order details"), is("PUBLIC.BOOKS.order%20details"));
    assertThat(SegmentEncoder.encode("a/b"), is("a%2Fb"));
    assertThat(SegmentEncoder.encode("100%?#"), is("100%25%3F%23"));
    assertThat(SegmentEncoder.encode("a\"b<c>d"), is("a%22b%3Cc%3Ed"));
    assertThat(
        SegmentEncoder.encode("a\\b^c`d{e|f}g[h]i"), is("a%5Cb%5Ec%60d%7Be%7Cf%7Dg%5Bh%5Di"));
    assertThat(SegmentEncoder.encode("a\tb\nc"), is("a%09b%0Ac"));
  }

  @Test
  @DisplayName("Keeps characters that are legal in a path segment")
  public void legalCharacters() {
    assertThat(SegmentEncoder.encode("ORDER$ITEMS"), is("ORDER$ITEMS"));
    assertThat(SegmentEncoder.encode("PRICE@2"), is("PRICE@2"));
    assertThat(SegmentEncoder.encode("a;b=c,d+e&f'(g)*:h-i._~!j"), is("a;b=c,d+e&f'(g)*:h-i._~!j"));
  }

  @Test
  @DisplayName("Keeps non-ASCII letters and encodes invisible characters")
  public void nonAsciiCharacters() {
    assertThat(SegmentEncoder.encode("注文"), is("注文"));
    assertThat(SegmentEncoder.encode("café"), is("café"));
    assertThat(SegmentEncoder.encode("a‮b c"), is("a%E2%80%AEb%C2%A0c"));
    assertThat(SegmentEncoder.encode("a b\u0085c"), is("a%E2%80%A8b%C2%85c"));
  }

  @Test
  @DisplayName("Encodes characters that an IRI does not allow")
  public void notAllowedInAnIri() {
    assertThat(SegmentEncoder.encode("ab"), is("a%EE%80%80b"));
    assertThat(SegmentEncoder.encode("a￾b"), is("a%EF%BF%BEb"));
    assertThat(SegmentEncoder.encode("a\uD800b"), is("a%EF%BF%BDb"));
    assertThat(SegmentEncoder.encode("a\uDC00"), is("a%EF%BF%BD"));
  }

  @Test
  @DisplayName("Keeps characters outside the basic plane unless they are noncharacters")
  public void supplementaryCharacters() {
    final String emoji = new String(Character.toChars(0x1F600));
    assertThat(SegmentEncoder.encode(emoji), is(emoji));
    final String noncharacter = new String(Character.toChars(0x1FFFE));
    assertThat(SegmentEncoder.encode(noncharacter), is("%F0%9F%BF%BE"));
  }

  @Test
  @DisplayName("Encodes null as empty")
  public void nullName() {
    assertThat(SegmentEncoder.encode(null), is(""));
  }

  @Test
  @DisplayName("Every encoded code point gives a valid URI")
  public void everyResultParses() throws URISyntaxException {
    for (int codePoint = 0; codePoint <= 0x10FFFF; codePoint++) {
      if (codePoint >= 0xD800 && codePoint <= 0xDFFF) {
        continue;
      }
      final String name = "a" + new String(Character.toChars(codePoint)) + "b";
      // Throws if the encoder lets through anything that java.net.URI rejects
      final URI uri = new URI("catalog://tables/" + SegmentEncoder.encode(name));
      assertThat(uri.getRawPath().startsWith("/"), is(true));
    }
    for (final String name : new String[] {"\uD800", "\uDC00", "a\uD800", "\uDC00b"}) {
      final URI uri = new URI("catalog://tables/" + SegmentEncoder.encode(name));
      assertThat(uri.getRawPath().startsWith("/"), is(true));
    }
  }
}

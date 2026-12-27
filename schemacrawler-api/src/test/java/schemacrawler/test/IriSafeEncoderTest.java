/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.net.URLDecoder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.utility.identity.IriSafeEncoder;
import schemacrawler.utility.identity.SegmentEncoder;

public class IriSafeEncoderTest {

  private static final IriSafeEncoder IRI_SAFE = new IriSafeEncoder();
  private static final SegmentEncoder SEGMENT = new SegmentEncoder();

  @Test
  @DisplayName("Everything else is percent-encoded as UTF-8, including characters a segment keeps")
  public void encoded() {
    assertThat(IRI_SAFE.apply("Order Details"), is("Order%20Details"));
    assertThat(IRI_SAFE.apply("a/b#c?d%e"), is("a%2Fb%23c%3Fd%25e"));
    assertThat(IRI_SAFE.apply("a;b,c"), is("a%3Bb%2Cc"));
    assertThat(IRI_SAFE.apply("a'b(c)"), is("a%27b%28c%29"));
    assertThat(IRI_SAFE.apply("\u0001"), is("%01"));
    assertThat(IRI_SAFE.apply("\uffff"), is("%EF%BF%BF"));
    assertThat(IRI_SAFE.apply("a\ud800b"), is("a%EF%BF%BDb"));

    // SegmentEncoder is ASCII only, but this encoder keeps the non-ASCII characters
    // of an IRI
    assertThat(SEGMENT.apply("caf\u00E9"), is("caf%C3%A9"));
    assertThat(IRI_SAFE.apply("caf\u00E9"), is("caf\u00E9"));
  }

  @Test
  @DisplayName("Encoding is injective: the percent sign is encoded, so no two names collide")
  public void injective() {
    // An encoded form of one name must not read as the literal text of another
    assertThat(IRI_SAFE.apply("A"), is("A"));
    assertThat(IRI_SAFE.apply("%41"), is("%2541"));
    assertThat(IRI_SAFE.apply("a b"), is("a%20b"));
    assertThat(IRI_SAFE.apply("a%20b"), is("a%2520b"));

    final List<String> names =
        List.of(
            "A",
            "a",
            "%41",
            "%2541",
            "a b",
            "a%20b",
            "a+b",
            "a;b",
            "a%3Bb",
            "a,b",
            "ref-X",
            "ref%2DX",
            "",
            "%",
            "%%",
            "caf\u00e9",
            "cafe\u0301",
            "注文",
            "\ud83d\ude00",
            "\uffff",
            "\ufffd",
            "a\tb",
            "a\u0000b");
    final Set<String> encodedNames = new HashSet<>();
    for (final String name : names) {
      final String encoded = IRI_SAFE.apply(name);
      assertThat("Duplicate encoding for <" + name + ">", encodedNames.add(encoded), is(true));
      // The encoded form decodes to the original; "+" is always encoded, so
      // URLDecoder is exact
      assertThat(URLDecoder.decode(encoded, UTF_8), is(name));
    }
  }

  @Test
  @DisplayName("Names are encoded as stored, without Unicode normalization")
  public void noNormalization() {
    final String precomposed = "caf\u00e9";
    final String decomposed = "cafe\u0301";
    assertThat(IRI_SAFE.apply(precomposed), is(precomposed));
    // The combining accent is kept as it is, and the two spellings stay different
    assertThat(IRI_SAFE.apply(decomposed), is(decomposed));
    assertThat(IRI_SAFE.apply(precomposed).equals(IRI_SAFE.apply(decomposed)), is(false));
  }

  @Test
  @DisplayName("Unpaired surrogates are the one case that is not injective")
  public void unpairedSurrogates() {
    // Both become the replacement character, so two such names share an IRI
    assertThat(IRI_SAFE.apply("a\ud800b"), is(IRI_SAFE.apply("a\ufffdb")));
    assertThat(IRI_SAFE.apply("a\ud800b"), is(IRI_SAFE.apply("a\udc00b")));
  }

  @Test
  @DisplayName("Unreserved characters are kept")
  public void unreserved() {
    assertThat(IRI_SAFE.apply("Order_Details-1.x~"), is("Order_Details-1.x~"));
    assertThat(IRI_SAFE.apply("注文"), is("注文"));
    assertThat(IRI_SAFE.apply(null), is(""));
  }
}

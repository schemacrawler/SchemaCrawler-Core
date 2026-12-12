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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.utility.identity.IriSafeEncoder;
import schemacrawler.utility.identity.SegmentEncoder;

public class IriSafeEncoderTest {

  private static final IriSafeEncoder IRI_SAFE = new IriSafeEncoder();
  private static final SegmentEncoder SEGMENT = new SegmentEncoder();

  @Test
  @DisplayName("Unreserved characters are kept")
  public void unreserved() {
    assertThat(IRI_SAFE.apply("Order_Details-1.x~"), is("Order_Details-1.x~"));
    assertThat(IRI_SAFE.apply("注文"), is("注文"));
    assertThat(IRI_SAFE.apply(null), is(""));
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
  @DisplayName("Everything else is percent-encoded as UTF-8, including characters a segment keeps")
  public void encoded() {
    assertThat(IRI_SAFE.apply("Order Details"), is("Order%20Details"));
    assertThat(IRI_SAFE.apply("a/b#c?d%e"), is("a%2Fb%23c%3Fd%25e"));
    assertThat(IRI_SAFE.apply("a;b,c"), is("a%3Bb%2Cc"));
    assertThat(IRI_SAFE.apply("a'b(c)"), is("a%27b%28c%29"));
    assertThat(IRI_SAFE.apply("\u0001"), is("%01"));
    assertThat(IRI_SAFE.apply("\uffff"), is("%EF%BF%BF"));
    assertThat(IRI_SAFE.apply("a\ud800b"), is("a%EF%BF%BDb"));

    // SegmentEncoder keeps characters that are legal in a path segment
    assertThat(SEGMENT.apply("a;b"), is("a;b"));
    assertThat(IRI_SAFE.apply("a;b"), is("a%3Bb"));
  }
}

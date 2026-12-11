/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LabelPlaceholdersTest {

  private final LabelPlaceholders placeholders =
      new LabelPlaceholders(
          "http://goat.example:18080/WebGoat", "http://wolf.example:19090/WebWolf", "tom");

  @Test
  @DisplayName("the addresses and the username are filled in")
  void fillsIn() {
    assertThat(placeholders.fill("[[webgoat.url]]/xxe/sampledtd"))
        .isEqualTo("http://goat.example:18080/WebGoat/xxe/sampledtd");
    assertThat(placeholders.fill("[[webwolf.url]]/files/[[username]]/test.dtd"))
        .isEqualTo("http://wolf.example:19090/WebWolf/files/tom/test.dtd");
    assertThat(placeholders.fill("from [[webgoat.address]] to [[webwolf.address]]"))
        .isEqualTo("from goat.example:18080 to wolf.example:19090");
  }

  @Test
  @DisplayName("an address without a port is only the host")
  void addressWithoutPort() {
    var defaultPorts = new LabelPlaceholders("https://goat.example/WebGoat", null, "tom");

    assertThat(defaultPorts.fill("[[webgoat.address]] [[webwolf.url]]|"))
        .isEqualTo("goat.example |");
  }

  @Test
  @DisplayName("the values are HTML-escaped, because the texts are shown as HTML")
  void escapesValues() {
    var odd = new LabelPlaceholders("http://goat.example/a?b=1&c=2", "", "<b>tom</b>");

    assertThat(odd.fill("[[webgoat.url]] [[username]]"))
        .isEqualTo("http://goat.example/a?b=1&amp;c=2 &lt;b&gt;tom&lt;/b&gt;");
  }

  @Test
  @DisplayName("other text, also with brackets, stays as it is")
  void otherText() {
    assertThat(placeholders.fill("profile/{Buffalo Bills Id} and [[unknown]]"))
        .isEqualTo("profile/{Buffalo Bills Id} and [[unknown]]");
    assertThat(placeholders.fill(null)).isNull();
  }
}

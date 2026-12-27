/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.i18n.Language;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

class AsciiDoctorTemplateResolverTest {

  private final Map<String, String> documents = new HashMap<>();
  private final AsciiDoctorTemplateResolver resolver =
      new AsciiDoctorTemplateResolver(
          new Language(new AcceptHeaderLocaleResolver()),
          new DefaultResourceLoader() {
            @Override
            public Resource getResource(String location) {
              var text = documents.get(location.replace("classpath:/", ""));
              return text == null
                  ? super.getResource(location)
                  : new ByteArrayResource(text.getBytes(StandardCharsets.UTF_8));
            }
          });

  @BeforeEach
  void openInEnglish() {
    browserLanguage("en");
  }

  @AfterEach
  void clear() {
    RequestContextHolder.resetRequestAttributes();
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("an edited document is converted again")
  void editedDocument() throws IOException {
    documents.put("a.adoc", "*first*");
    assertThat(html("a.adoc")).contains("<strong>first</strong>");

    documents.put("a.adoc", "*second*");
    assertThat(html("a.adoc")).contains("<strong>second</strong>");
  }

  @Test
  @DisplayName("a document with the username is not shared between users")
  void usernameIsNotShared() throws IOException {
    documents.put("a.adoc", "Hello username:user[]");

    logIn("tom");
    assertThat(html("a.adoc")).contains("tom");
    logIn("jerry");
    assertThat(html("a.adoc")).contains("jerry").doesNotContain("tom");
  }

  @Test
  @DisplayName("each language gets its own translation")
  void translations() throws IOException {
    documents.put("a.adoc", "English");
    documents.put("a_nl.adoc", "Nederlands");
    documents.put("b.adoc", "language {lang}");

    assertThat(html("a.adoc")).contains("English");
    assertThat(html("b.adoc")).contains("language en");
    browserLanguage("nl");
    assertThat(html("a.adoc")).contains("Nederlands");
    assertThat(html("b.adoc")).contains("language nl");
  }

  @Test
  @DisplayName("a wildcard Accept-Language header falls back instead of breaking the page")
  void wildcardAcceptLanguage() throws IOException {
    documents.put("a.adoc", "language {lang}");

    var request = new MockHttpServletRequest();
    request.addHeader("Accept-Language", "*");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    assertThat(html("a.adoc")).contains("language en");
  }

  private String html(String name) throws IOException {
    var resource = resolver.computeTemplateResource(null, null, null, "doc:" + name, null, null);
    try (var reader = resource.reader()) {
      var writer = new StringWriter();
      reader.transferTo(writer);
      return writer.toString();
    }
  }

  private static void browserLanguage(String language) {
    var request = new MockHttpServletRequest();
    request.addHeader("Accept-Language", language);
    request.addPreferredLocale(Locale.of(language));
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
  }

  private static void logIn(String username) {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new TestingAuthenticationToken(new WebGoatUser(username, "password"), null));
  }
}

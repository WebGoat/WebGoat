/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.options.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class SpoofCookieLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("SpoofCookie");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the decoded cookie is enough to make a cookie for Tom")
  void spoofCookie() {
    lesson.goToPage(2);
    logIn("webgoat", "wrong");
    assertThat(lesson.feedback()).isVisible();

    logIn("webgoat", "webgoat");
    assertThat(lesson.output()).containsText("spoof_auth=");
    assertThat(lesson.field("username")).isDisabled();
    lesson.assertNotSolved(2);

    var cookie = authCookie();
    var salt = decode(cookie.value).substring("webgoat".length());
    cookie.value = encode("tom" + salt);
    lesson.getPage().context().addCookies(List.of(cookie));
    lesson.refreshPage();
    logIn("tom", "unknown");

    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("deleting the cookie makes it possible to log in again")
  void deleteCookie() {
    lesson.goToPage(2);
    logIn("admin", "admin");
    assertThat(lesson.field("username")).isDisabled();

    lesson.getVisibleLessonPage().getByText("Delete cookie").click();

    assertThat(lesson.field("username")).isEnabled();
    assertThat(lesson.getPage().context().cookies())
        .noneMatch(cookie -> cookie.name.equals("spoof_auth"));
    logIn("webgoat", "webgoat");
    assertThat(lesson.output()).containsText("Cookie details for user webgoat");
  }

  private void logIn(String username, String password) {
    lesson.field("username").fill(username);
    lesson.field("password").fill(password);
    lesson.button("Access").click();
  }

  private Cookie authCookie() {
    return lesson.getPage().context().cookies().stream()
        .filter(cookie -> cookie.name.equals("spoof_auth"))
        .findFirst()
        .orElseThrow();
  }

  private String decode(String value) {
    var hex = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    var reversed = new String(HexFormat.of().parseHex(hex), StandardCharsets.UTF_8);
    return new StringBuilder(reversed).reverse().toString();
  }

  private String encode(String value) {
    var reversed = new StringBuilder(value).reverse().toString();
    var hex = HexFormat.of().formatHex(reversed.getBytes(StandardCharsets.UTF_8));
    return Base64.getEncoder().encodeToString(hex.getBytes(StandardCharsets.UTF_8));
  }
}

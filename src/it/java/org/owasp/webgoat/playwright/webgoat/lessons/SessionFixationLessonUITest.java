/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FilePayload;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

/**
 * The attacker console gets a session ID, a page on WebWolf plants it in the browser, Jane logs in
 * and the attacker opens her account with the planted ID.
 */
class SessionFixationLessonUITest extends PlaywrightTest {

  private static final Pattern SESSION_ID = Pattern.compile("SHOPSESSION=([0-9a-f]+);");

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("SessionFixation");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("a session ID planted from WebWolf is logged in as Jane after her login")
  void fixateJanesSession() {
    lesson.goToPage(3);
    assertThat(URI.create(webWolfURL("files")).getHost())
        .as("WebWolf and WebGoat must use the same host name to share cookies")
        .isEqualTo(URI.create(webGoatUrl("start.mvc")).getHost());

    lesson.button("1. Visit the Goat Shop").click();
    var exchange = lesson.getVisibleLessonPage().locator("#sessionfixation-exchange");
    assertThat(exchange).containsText("Set-Cookie: SHOPSESSION=");
    var matcher = SESSION_ID.matcher(exchange.textContent());
    assertThat(matcher.find()).as("session ID in %s", exchange.textContent()).isTrue();
    var sessionId = matcher.group(1);
    assertThat(lesson.getPage().context().cookies())
        .as("the attacker's cookie stays out of the browser")
        .noneMatch(cookie -> cookie.name.equals("SHOPSESSION"));

    openAccount(sessionId);
    assertThat(lesson.feedback()).containsText("nobody logged in");
    lesson.assertNotSolved(3);

    plantFromWebWolf(sessionId);

    lesson.field("customer").fill("jane");
    lesson.field("password").fill("GoatLover42");
    lesson.button("Log in").click();
    var status = lesson.getVisibleLessonPage().locator("#sessionfixation-shop-status");
    assertThat(status).containsText("Logged in as jane");
    assertThat(status).not().containsText("made a new one");

    openAccount(sessionId);
    assertThat(lesson.output()).containsText("Jane Goatley");
    lesson.assertSolved(3);
  }

  @Test
  @DisplayName("the mitigation page shows the cookie prefix with its underscores")
  void cookiePrefix() {
    lesson.goToPage(5);
    assertThat(lesson.getVisibleLessonPage()).containsText("__Host-SESSION");
    assertThat(lesson.getVisibleLessonPage().getByText("RFC 6265bis, section 4.1.3.2"))
        .hasAttribute(
            "href",
            "https://datatracker.ietf.org/doc/html/draft-ietf-httpbis-rfc6265bis#name-the-__host-prefix");
  }

  @Test
  @DisplayName("the quiz is solved with the right answers")
  void quiz() {
    lesson.goToPage(6);
    lesson.answerQuiz(1, 1, 0, 0);
    lesson.assertSolved(6);
  }

  private void openAccount(String sessionId) {
    lesson.field("session").fill(sessionId);
    lesson.button("Open account page").click();
  }

  /** Upload a page that sets the shop cookie to WebWolf and open it in the same browser. */
  private void plantFromWebWolf(String sessionId) {
    var cookiePath = URI.create(webGoatUrl("SessionFixation")).getPath();
    var html =
        "<html><body><script>document.cookie = 'SHOPSESSION=%s; path=%s';</script>Hi Jane!</body></html>"
            .formatted(sessionId, cookiePath);
    var name = "goat-deals-%d.html".formatted(System.nanoTime());

    Page webWolf = lesson.getPage().context().newPage();
    Navigation.navigate(webWolf, webWolfURL("files"));
    webWolf
        .locator("input[type=file]")
        .setInputFiles(new FilePayload(name, "text/html", html.getBytes(StandardCharsets.UTF_8)));
    webWolf.getByText("Upload files").click();
    var link = webWolf.getByText(name, new Page.GetByTextOptions().setExact(true));
    assertThat(link).isVisible();

    link.click();
    assertThat(webWolf.locator("body")).containsText("Hi Jane!");
    assertThat(webWolf.context().cookies(webGoatUrl("SessionFixation/shop/cart")))
        .as("planted cookie for WebGoat")
        .anyMatch(cookie -> cookie.name.equals("SHOPSESSION") && cookie.value.equals(sessionId));
    webWolf.close();
  }
}

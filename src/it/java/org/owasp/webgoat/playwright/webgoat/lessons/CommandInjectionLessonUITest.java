/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Route;
import java.util.Locale;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.CommandInjectionLessonPage;

public class CommandInjectionLessonUITest extends PlaywrightTest {

  private CommandInjectionLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("CommandInjection");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new CommandInjectionLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Complete the Command Injection lesson via the UI")
  void shouldSolveCommandInjectionLesson() {
    // Safety acknowledgement
    lessonPage.navigateTo(3);
    lessonPage.acknowledgeSafety();

    lessonPage.navigateTo(4);
    boolean isWindows = System.getProperty("os.name", "").toLowerCase(Locale.US).contains("win");
    String expectedCommand =
        isWindows ? "cmd.exe /c ping -n 1 localhost" : "/bin/sh -c ping -c 1 localhost";
    lessonPage.solveTask1(expectedCommand);
    assertThat(lessonPage.task1Output()).containsText(expectedCommand);

    lessonPage.navigateTo(5);
    lessonPage.solveTask2(isWindows);

    lessonPage.navigateTo(6);
    lessonPage.solveTask3(isWindows);
    assertThat(lessonPage.task3FlagFeedback()).containsText("Flag captured");

    lessonPage.navigateTo(7);
    lessonPage.solveTask4(isWindows);
    assertThat(lessonPage.task4KeyFeedback()).containsText("Great!");

    lessonPage.navigateTo(8);
    lessonPage.configureTask5();
    assertThat(lessonPage.task5Feedback()).containsText("Configuration hardened");

    // Best practices page loads
    lessonPage.navigateTo(9);
  }

  @Test
  @DisplayName("Without the acknowledgement there is a clear message and a formatted stack trace")
  void shouldShowTheMessageAndStackTrace() {
    lessonPage.navigateTo(8);
    var container = submitConfiguration();

    assertThat(container.locator(".attack-feedback"))
        .hasText("Acknowledge the safety warning before running commands.");
    var stackTrace = container.locator(".attack-output > pre.wg-stack-trace");
    assertThat(stackTrace).isVisible();
    assertThat(stackTrace).hasCSS("white-space", "pre");
    Assertions.assertThat(stackTrace.textContent())
        .startsWith("org.springframework.web.server.ResponseStatusException")
        .containsPattern("\\R\\tat org\\.owasp\\.webgoat")
        .doesNotContain("ntat");
  }

  @Test
  @DisplayName("A server error is shown as text and another 403 response as before")
  void shouldShowServerErrorsAsText() throws Exception {
    lessonPage.navigateTo(8);

    try (var response =
        respondWith("{\"message\":\"<b>message</b>\",\"trace\":\"<b>trace</b>\\n\\tat line\"}")) {
      var container = submitConfiguration();
      assertThat(container.locator(".attack-feedback")).hasText("<b>message</b>");
      assertThat(container.locator(".wg-stack-trace")).containsText("<b>trace</b>");
      assertThat(container.locator(".attack-feedback b, .attack-output b")).hasCount(0);
    }

    try (var response = respondWith("<b>denied</b>")) {
      assertThat(submitConfiguration().locator(".attack-feedback b")).hasText("denied");
    }
  }

  private AutoCloseable respondWith(String body) {
    return lessonPage
        .getPage()
        .route(
            "**/CommandInjection/task5/evaluate",
            route -> route.fulfill(new Route.FulfillOptions().setStatus(403).setBody(body)));
  }

  /** Submit the last assignment and return the part of the page that shows the response. */
  private Locator submitConfiguration() {
    var form = lessonPage.getPage().locator("#task5-form");
    form.locator("button[type='submit']").click();
    return lessonPage
        .getPage()
        .locator(".attack-container")
        .filter(new Locator.FilterOptions().setHas(form));
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

class IDORLessonUITest extends PlaywrightTest {

  private static final LessonName LESSON = new LessonName("IDOR");
  private static final String OTHER_PROFILE = "IDOR/profile/2342388";

  private ShellPage shell;

  @BeforeEach
  void openLesson(Browser browser) {
    shell = new ShellPage(Authentication.sylvester(browser));
    shell.resetLesson(LESSON);
    shell.open(LESSON);
  }

  @Test
  @DisplayName("Walk through the Insecure Direct Object References lesson")
  void shouldCompleteLesson() {
    // Page 2 - log in as Tom
    goToPage(2);
    field("username").fill("tom");
    field("password").fill("cat");
    button("Submit").click();
    assertThat(feedback()).containsText("You are now logged in as tom");

    // Page 3 - the profile on the page shows less than the response
    goToPage(3);
    var response =
        shell
            .getPage()
            .waitForResponse(
                r -> r.url().endsWith("/IDOR/profile"), () -> button("View Profile").click());
    assertThat(response.text()).contains("\"userId\"", "\"role\"");
    var profile = shell.getVisibleLessonPage().locator("#idor-profile");
    assertThat(profile).containsText("name:Tom Cat");
    assertThat(profile).containsText("color:yellow");
    assertThat(profile).containsText("size:small");
    assertThat(profile).not().containsText("2342384");

    field("attributes").fill("userId,role");
    button("Submit Diffs").click();
    assertThat(feedback()).containsText("Correct, the two attributes not displayed");

    // Page 4 - view the own profile through another path
    goToPage(4);
    field("url").fill("WebGoat/IDOR/profile/2342384");
    button("Submit").click();
    assertThat(feedback()).containsText("Congratulations");

    // Page 5 - view and change somebody else's profile with changed requests
    goToPage(5);
    assertThat(button("View Profile")).hasCount(2);
    assertThat(sendFromPage("GET", null)).containsPattern("\"lessonCompleted\"\\s*:\\s*true").contains("Buffalo Bill");
    var changes =
        Map.of(
            "role", "1",
            "color", "red",
            "size", "large",
            "name", "Buffalo Bill",
            "userId", "2342388");
    assertThat(sendFromPage("PUT", changes)).containsPattern("\"lessonCompleted\"\\s*:\\s*true").contains("red");

    // Page 6 - explanation
    goToPage(6);
  }

  private void goToPage(int pageNumber) {
    shell.pageLink(pageNumber).click();
    assertThat(shell.currentPageLink()).hasText(String.valueOf(pageNumber));
    assertThat(shell.getVisibleLessonPage()).hasCount(1);
  }

  private Locator field(String name) {
    return shell.getVisibleLessonPage().locator("input[name='%s']".formatted(name));
  }

  private Locator button(String name) {
    return shell
        .getVisibleLessonPage()
        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  private Locator feedback() {
    return shell.getVisibleLessonPage().locator(".attack-container .attack-feedback");
  }

  /** Send a request for the other profile, as a student does in the browser console. */
  private String sendFromPage(String method, Map<String, String> body) {
    return (String)
        shell
            .getPage()
            .evaluate(
                "async ({ path, method, body }) => (await fetch(path, { method,"
                    + " headers: { 'Content-Type': 'application/json' },"
                    + " body: body ? JSON.stringify(body) : undefined })).text()",
                body == null
                    ? Map.of("path", OTHER_PROFILE, "method", method)
                    : Map.of("path", OTHER_PROFILE, "method", method, "body", body));
  }
}

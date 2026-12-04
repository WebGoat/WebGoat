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
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

class InsecureLoginLessonUITest extends PlaywrightTest {

  @Test
  @DisplayName("the intercepted login request contains the credentials that solve the assignment")
  void interceptCredentials(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.resetLesson(new LessonName("InsecureLogin"));
    shell.openHash("lesson/InsecureLogin.lesson/1");
    assertThat(shell.currentPageLink()).hasText("2");
    var assignment = shell.getVisibleLessonPage().locator(".attack-container");
    var solvedMark = assignment.locator(".assignment-success i");

    var response =
        shell
            .getPage()
            .waitForResponse(
                r -> r.url().endsWith("/InsecureLogin/login"),
                () -> button(assignment, "Log in").click());
    assertThat(response.status()).isEqualTo(202);
    var body = response.request().postData();

    var username = assignment.getByPlaceholder("username");
    var password = assignment.getByPlaceholder("password");
    username.fill("CaptainJack");
    password.fill("wrong");
    button(assignment, "Submit").click();
    assertThat(assignment.locator(".attack-feedback")).containsText("not correct");
    assertThat(solvedMark).hasClass(Pattern.compile("\\bhidden\\b"));

    username.fill(valueOf(body, "username"));
    password.fill(valueOf(body, "password"));
    button(assignment, "Submit").click();
    assertThat(assignment.locator(".attack-feedback")).containsText("Congratulations");
    assertThat(solvedMark).not().hasClass(Pattern.compile("\\bhidden\\b"));
    assertThat(shell.getPage().locator(".attack-link.solved-true")).hasText("2");
  }

  private Locator button(Locator assignment, String name) {
    return assignment.getByRole(
        AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  private String valueOf(String json, String field) {
    var matcher = Pattern.compile("\"%s\"\\s*:\\s*\"([^\"]+)\"".formatted(field)).matcher(json);
    assertThat(matcher.find()).as("%s in %s", field, json).isTrue();
    return matcher.group(1);
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

class Challenge7UITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("Challenge7");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the reset link of the administrator gives the flag")
  void useAdminLink() {
    assertThat(lesson.getPage().request().get(webGoatUrl("challenge/7/.git"))).isOK();
    lesson.field("email").fill(Authentication.getSylvester().name() + "@webgoat.org");
    lesson
        .getPage()
        .waitForResponse("**/challenge/7", () -> lesson.button("Reset Password").click());
    var link = lesson.readMailLink("Your password reset link for challenge 7");
    var linkStart = webGoatUrl("challenge/7/reset-password/");
    assertThat(link).startsWith(linkStart);
    // The e-mail alone does not solve the challenge.
    lesson.assertNotSolved(1);

    // The Git repository contains the code that creates this link.
    var reset = lesson.getPage().context().newPage();
    Navigation.navigate(reset, link);
    assertThat(reset.locator("body")).containsText("not the reset link for admin");
    Navigation.navigate(reset, linkStart + "375afe1104f4a487a73823c50a9292a2");
    var flag = AssignmentPage.findFlag(reset.locator("body").textContent());
    reset.close();

    lesson.submitFlag("wrong");
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(1);
    lesson.submitFlag(flag);
    assertThat(lesson.feedback()).containsText("Congratulations");
    lesson.assertSolved(1);
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

class WebWolfIntroductionLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("WebWolfIntroduction");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("WebWolf receives the code from the password reset page")
  void readCodeInWebWolf() {
    lesson.goToPage(3);
    lesson.field("uniqueCode").fill("wrong");
    lesson.button("Go").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(3);

    var resetPage =
        lesson
            .getPage()
            .waitForPopup(
                () ->
                    lesson
                        .getVisibleLessonPage()
                        .getByText("Click here to reset your password")
                        .click());
    resetPage.getByLabel("Password").fill("secret");
    resetPage.getByText("Save").click();
    resetPage.waitForURL("**/landing?uniqueCode=*");

    Navigation.navigate(resetPage, webWolfURL("requests"));
    var code =
        Pattern.compile("uniqueCode=(\\w+)").matcher(resetPage.locator("body").textContent());
    assertThat(code.find()).as("request in WebWolf").isTrue();
    resetPage.close();

    lesson.field("uniqueCode").fill(code.group(1));
    lesson.button("Go").click();

    lesson.assertSolved(3);
  }
}

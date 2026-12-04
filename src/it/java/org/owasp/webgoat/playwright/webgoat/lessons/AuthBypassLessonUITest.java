/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class AuthBypassLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("AuthBypass");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("renamed security questions bypass the verification")
  void renameSecurityQuestions() {
    lesson.goToPage(2);
    lesson.field("secQuestion0").fill("teacher");
    lesson.field("secQuestion1").fill("street");
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    for (int i = 0; i < 2; i++) {
      lesson
          .field("secQuestion" + i)
          .evaluate("(input, name) => { input.name = name; }", "secQuestion" + (i + 2));
    }
    lesson.button("Submit").click();

    lesson.assertSolved(2);
    assertThat(lesson.field("newPassword")).isVisible();
    assertThat(lesson.field("secQuestion2")).hasCount(0);
  }
}

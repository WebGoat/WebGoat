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

class Challenge5UITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("Challenge5");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("login rejects SQL injection and accepts valid credentials")
  void loginWithValidCredentials() {
    lesson.field("username_login").fill("Larry");
    lesson.field("password_login").fill("wrong");
    lesson.button("Log In").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(1);

    lesson.field("password_login").fill("1' or '1'='1");
    lesson.button("Log In").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(1);

    lesson.field("password_login").fill("larryknows");
    lesson.button("Log In").click();
    lesson.submitFlagFromFeedback();
    lesson.assertSolved(1);
  }
}

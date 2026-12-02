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

class HttpParameterPollutionLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("HttpParameterPollution");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("two different values are read in different ways")
  void observeParameters() {
    lesson.goToPage(2);
    lesson.button("Submit").click();
    assertThat(lesson.output()).containsText("[WebGoat, WebGoat]");
    lesson.assertNotSolved(2);

    lesson.field("name").last().fill("WebWolf");
    lesson.button("Submit").click();

    assertThat(lesson.output()).containsText("[WebGoat, WebWolf]");
    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("a second recipient receives the transfer")
  void addRecipient() {
    lesson.goToPage(3);
    lesson.button("Transfer").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(3);

    lesson
        .field("recipient")
        .evaluate(
            "input => { const copy = input.cloneNode(); copy.removeAttribute('id');"
                + " copy.value = 'attacker'; input.after(copy); }");
    lesson.button("Transfer").click();

    lesson.assertSolved(3);
  }
}

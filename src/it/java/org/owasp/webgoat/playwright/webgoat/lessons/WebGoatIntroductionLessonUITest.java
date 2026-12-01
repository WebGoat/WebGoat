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

class WebGoatIntroductionLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("WebGoatIntroduction");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the code from the mailbox solves the assignment")
  void readCodeInMailbox() {
    lesson.goToPage(2);
    lesson.field("uniqueCode").fill("wrong");
    lesson.button("Go").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    lesson.field("email").fill(Authentication.getSylvester().name() + "@webgoat.org");
    lesson.button("Send e-mail").click();
    assertThat(lesson.feedback()).containsText(Authentication.getSylvester().name());

    var mail = lesson.readMail("Test messages from WebGoat");
    var code = Pattern.compile("unique code is: (\\w+)").matcher(mail);
    assertThat(code.find()).isTrue();

    lesson.field("uniqueCode").fill(code.group(1));
    lesson.button("Go").click();

    lesson.assertSolved(2);
  }
}

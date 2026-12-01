/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class Challenge1UITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("Challenge1");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the logo contains the PIN code for the password")
  void readPinCode() {
    lesson.field("password").fill("!!webgoat_admin_1234!!");
    lesson.button("Sign in").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(1);

    var logo = lesson.getPage().request().get(webGoatUrl("challenge/logo")).body();
    var pinCode =
        new String(Arrays.copyOfRange(logo, 81216, 81220), StandardCharsets.US_ASCII);
    assertThat(pinCode).matches("\\d{4}");
    lesson.field("password").fill("!!webgoat_admin_%s!!".formatted(pinCode));
    var response =
        lesson
            .getPage()
            .waitForResponse("**/challenge/1", () -> lesson.button("Sign in").click());
    assertThat(response.request().postData()).contains("webgoat_admin_" + pinCode);
    assertThat(response.text()).containsPattern("\"lessonCompleted\"\\s*:\\s*true");

    lesson.submitFlagFromFeedback();
    lesson.assertSolved(1);
  }
}

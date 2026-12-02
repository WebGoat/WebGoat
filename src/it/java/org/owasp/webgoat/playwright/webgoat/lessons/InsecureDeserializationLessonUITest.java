/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import org.dummy.insecure.framework.VulnerableTaskHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.lessons.deserialization.SerializationHelper;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class InsecureDeserializationLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("InsecureDeserialization");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the serialized object delays the response")
  void delayResponse() throws Exception {
    lesson.goToPage(5);
    lesson.field("token").fill(SerializationHelper.toString("text"));
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(5);

    var windows = System.getProperty("os.name").startsWith("Windows");
    var task =
        new VulnerableTaskHolder("wait", windows ? "ping localhost -n 5" : "sleep 5");
    lesson.field("token").fill(SerializationHelper.toString(task));
    var response =
        lesson
            .getPage()
            .waitForResponse(
                "**/InsecureDeserialization/task", () -> lesson.button("Submit").click());
    assertThat(response.ok()).isTrue();

    lesson.assertSolved(5);
  }
}

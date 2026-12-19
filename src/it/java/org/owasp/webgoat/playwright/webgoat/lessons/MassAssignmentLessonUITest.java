/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.MassAssignmentLessonPage;

public class MassAssignmentLessonUITest extends PlaywrightTest {

  private MassAssignmentLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("MassAssignment");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new MassAssignmentLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Bypass both denylists, pick the fix and the test, and pass the quiz")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.saveWithExtraField("ma-stage1-form", "membership", "PREMIUM");
    assertThat(lessonPage.output("ma-stage1-form")).containsText("Not bound: membership");
    lessonPage.saveWithExtraField("ma-stage1-form", "membership.tier", "PREMIUM");
    assertThat(lessonPage.feedback("ma-stage1-form")).containsText("Premium for free");

    lessonPage.navigateTo(3);
    lessonPage.saveWithExtraField("ma-stage2-form", "roles[1]", "ADMIN");
    assertThat(lessonPage.feedback("ma-stage2-form")).containsText("You are an admin now");

    lessonPage.navigateTo(4);
    lessonPage.chooseFixes("A", "B", "C");
    assertThat(lessonPage.feedback("ma-fix-form")).containsText("still a denylist");
    lessonPage.chooseFixes("B", "C");
    assertThat(lessonPage.feedback("ma-fix-form")).containsText("Right.");
    lessonPage.saveWithExtraField("ma-fixed-form", "roles[1]", "ADMIN");
    assertThat(lessonPage.output("ma-fixed-form")).containsText("Not bound: roles[1]");

    lessonPage.navigateTo(5);
    lessonPage.chooseTest("A");
    assertThat(lessonPage.feedback("ma-test-form")).containsText("passes on the stage 2 code");
    lessonPage.chooseTest("B");
    assertThat(lessonPage.feedback("ma-test-form")).containsText("Right.");

    lessonPage.navigateTo(7);
    lessonPage.solveQuiz();
  }
}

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

class LessonTemplateLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("LessonTemplate");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the sample assignment shows its feedback and output")
  void solveSampleAssignment() {
    lesson.goToPage(6);
    lesson.field("param1").fill("wrong");
    lesson.field("param2").fill("value");
    lesson.button("Submit").click();
    assertThat(lesson.output()).containsText("Custom output for this failure scenario");
    lesson.assertNotSolved(6);

    lesson.field("param1").fill("secr37Value");
    lesson.button("Submit").click();

    assertThat(lesson.output()).containsText("Custom Output");
    lesson.assertSolved(6);
  }

  @Test
  @DisplayName("the example quiz marks wrong and correct answers")
  void solveQuiz() {
    lesson.goToPage(7);
    lesson.answerQuiz(0, 2);
    assertThat(lesson.quizQuestions("incorrect")).hasCount(1);
    assertThat(lesson.quizQuestions("correct")).hasCount(1);
    lesson.assertNotSolved(7);

    lesson.answerQuiz(1, 2);
    assertThat(lesson.quizQuestions("correct")).hasCount(2);
    lesson.assertSolved(7);
  }
}

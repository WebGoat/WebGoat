/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class CIALessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("CIA");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the quiz marks wrong and correct answers")
  void solveQuiz() {
    List<String> quizRequests = new CopyOnWriteArrayList<>();
    lesson
        .getPage()
        .onRequest(
            request -> {
              if (request.url().endsWith("/cia/quiz")) {
                quizRequests.add(request.method());
              }
            });

    lesson.goToPage(5);
    lesson.answerQuiz(0, 0, 0, 0);
    assertThat(lesson.quizQuestions("incorrect")).hasCount(3);
    assertThat(lesson.quizQuestions("correct")).hasCount(1);
    // The marks come with the answer, no second request asks for them.
    assertThat(quizRequests).containsExactly("POST");
    lesson.assertNotSolved(5);

    lesson.answerQuiz(2, 0, 3, 1);
    assertThat(lesson.quizQuestions("correct")).hasCount(4);
    lesson.assertSolved(5);
  }
}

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
import org.owasp.webgoat.playwright.webgoat.pages.lessons.SessionFixationLessonPage;

public class SessionFixationLessonUITest extends PlaywrightTest {

  private SessionFixationLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("SessionFixation");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new SessionFixationLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Fixate a session, pick the fix, and pass the quiz")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.startSession();
    String sessionId = lessonPage.sessionIdFromStart();
    assertThat(lessonPage.output("sf-start-form")).containsText("anonymous");

    lessonPage.signInVictim(sessionId);
    assertThat(lessonPage.feedback("sf-victim-form"))
        .containsText("Alice followed the link and signed in");
    assertThat(lessonPage.output("sf-victim-form")).containsText("Alice Morgan");

    lessonPage.openPortal(sessionId);
    assertThat(lessonPage.feedback("sf-portal-form"))
        .containsText("You are now signed in as Alice");
    assertThat(lessonPage.output("sf-portal-form")).containsText("Attacker browser");

    lessonPage.navigateTo(3);
    lessonPage.chooseFixes("A", "B", "C");
    assertThat(lessonPage.feedback("sf-fix-form")).containsText("Longer random session IDs");
    lessonPage.chooseFixes("A", "B");
    assertThat(lessonPage.feedback("sf-fix-form")).containsText("Right.");

    lessonPage.navigateTo(4);
    lessonPage.solveQuiz();
  }
}

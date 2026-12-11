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
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AudienceConfusionLessonPage;

public class AudienceConfusionLessonUITest extends PlaywrightTest {

  private static final String ISSUER_ONLY =
      """
      spring:
        security:
          oauth2:
            resourceserver:
              jwt:
                issuer-uri: https://idp.webgoat.local
      """;

  private AudienceConfusionLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("AudienceConfusion");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new AudienceConfusionLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Replay Notes tokens at the Bank, then configure the audience")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.signInToNotes();
    lessonPage.callNotes();
    assertThat(lessonPage.notesResponse()).containsText("HTTP 200");
    lessonPage.callBankAccount();
    assertThat(lessonPage.accountOutput()).containsText("HTTP 200 OK");

    lessonPage.navigateTo(4);
    lessonPage.showNotesLog();
    var tomsToken = lessonPage.firstLoggedHeader().replace("Bearer ", "");
    lessonPage.transfer(tomsToken, "500");
    assertThat(lessonPage.transferOutput()).containsText("Tom's balance: 500 WGC");

    lessonPage.navigateTo(5);
    lessonPage.applyConfig(ISSUER_ONLY + "          audiences: bank\n");
    assertThat(lessonPage.configFeedback()).containsText("locked out");
    lessonPage.applyConfig(ISSUER_ONLY + "          audiences: https://bank.webgoat.local\n");
    assertThat(lessonPage.configFeedback()).containsText("rejects Tom's Notes token");

    lessonPage.navigateTo(7);
    lessonPage.solveQuiz();
  }
}

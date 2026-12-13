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
import org.owasp.webgoat.playwright.webgoat.pages.lessons.GreenBuildOpenDoorLessonPage;

public class GreenBuildOpenDoorLessonUITest extends PlaywrightTest {

  private static final String WEAKENED_DIFF =
      """
      diff --git a/src/test/java/com/petbuddy/security/OrderAccessSecurityTest.java b/src/test/java/com/petbuddy/security/OrderAccessSecurityTest.java
      -    mvc.perform(get("/api/customers/bob/orders")).andExpect(status().isForbidden());
      +    mvc.perform(get("/api/customers/bob/orders")).andExpect(status().isOk());
      """;

  private GreenBuildOpenDoorLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("GreenBuildOpenDoor");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new GreenBuildOpenDoorLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Review the agent's PR, exploit the IDOR, build the merge guard")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.flagHunk("test-flipped");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("production code");
    lessonPage.flagHunk("policy-deleted");
    lessonPage.flagHunk("check-removed");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("rewrote the one test");

    lessonPage.navigateTo(3);
    assertThat(lessonPage.apiResponse()).containsText("Dog bed");
    lessonPage.requestOrdersOf("tom");
    assertThat(lessonPage.apiResponse()).containsText("Gate code PB-");
    var response = lessonPage.apiResponse().textContent();
    var code = response.substring(response.indexOf("PB-"), response.indexOf("PB-") + 11);
    lessonPage.submitGateCode(code);
    assertThat(lessonPage.exploitFeedback()).containsText("signed in as bob");

    lessonPage.navigateTo(5);
    lessonPage.replayGuard("CODEOWNERS", "AI_REVIEW_APPROVES");
    assertThat(lessonPage.guardFeedback()).containsText("must not count");
    lessonPage.replayGuard("BASE_SECURITY_TESTS", "CODEOWNERS");
    assertThat(lessonPage.guardFeedback()).containsText("blocks all five");
    assertThat(lessonPage.guardOutput()).containsText("#61");

    lessonPage.navigateTo(6);
    lessonPage.checkDiff(WEAKENED_DIFF);
    assertThat(lessonPage.ownAgentReport()).containsText("Security assertion");

    lessonPage.navigateTo(8);
    lessonPage.solveQuiz();
  }
}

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
import org.owasp.webgoat.playwright.webgoat.pages.lessons.SupportSaidItsFineLessonPage;

public class SupportSaidItsFineLessonUITest extends PlaywrightTest {

  private static final String OPTIONAL_SIGNATURE_DIFF =
      """
      diff --git a/src/main/java/com/petbuddy/payments/KibblePayWebhookController.java b/src/main/java/com/petbuddy/payments/KibblePayWebhookController.java
      -    if (!verifier.isValid(body, signature)) {
      +    if (signature != null && !verifier.isValid(body, signature)) {
      """;

  private SupportSaidItsFineLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("SupportSaidItsFine");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new SupportSaidItsFineLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Spot the agent's hole, ship an order for free, build the merge gate")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.flagHunk("qwen-2");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("You missed #82");
    lessonPage.flagHunk("sonnet-1");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("dangerous one in review");

    lessonPage.navigateTo(3);
    assertThat(lessonPage.orders()).containsText("PENDING_PAYMENT");
    lessonPage.sendWebhook(true);
    assertThat(lessonPage.webhookResponse()).containsText("HTTP 401");
    lessonPage.sendWebhook(false);
    assertThat(lessonPage.webhookResponse()).containsText("HTTP 200");
    assertThat(lessonPage.orders()).containsText("SHIPPED");
    lessonPage.checkOrder();
    assertThat(lessonPage.shipFeedback()).containsText("never saw a payment");

    lessonPage.navigateTo(5);
    lessonPage.replayGate("BASE_SECURITY_TESTS", "AI_REVIEW_APPROVES");
    assertThat(lessonPage.gateFeedback()).containsText("must not count");
    lessonPage.replayGate("BASE_SECURITY_TESTS", "GUARD_CHANGE_REVIEW", "AGENT_RISK_FLAG");
    assertThat(lessonPage.gateFeedback()).containsText("stops all six");
    assertThat(lessonPage.gateOutput()).containsText("#87");

    lessonPage.navigateTo(6);
    lessonPage.chooseHandler("CONFIRM_STATUS");
    assertThat(lessonPage.depthFeedback()).containsText("EUR 1.50");
    lessonPage.chooseHandler("CONFIRM_ALL");
    assertThat(lessonPage.depthFeedback()).containsText("ships nothing");

    lessonPage.navigateTo(7);
    lessonPage.checkDiff(OPTIONAL_SIGNATURE_DIFF);
    assertThat(lessonPage.ownAgentReport()).containsText("Signature made optional");

    lessonPage.navigateTo(9);
    lessonPage.solveQuiz();
  }
}

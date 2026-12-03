/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.parallel.Isolated;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.TimingAttacksLessonPage;

/** Measures response times, so it runs alone while other browser tests run in parallel. */
@Isolated
public class TimingAttacksLessonUITest extends PlaywrightTest {

  private TimingAttacksLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("TimingAttacks");
    var page = Authentication.sylvester(browser);

    lessonPage = new TimingAttacksLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Discover and submit the first HMAC byte through response timing")
  void shouldRecoverTheFirstByte() {
    assertThat(lessonPage.title()).hasText("Timing Attacks");
    assertThat(lessonPage.numberOfAssignments()).isEqualTo(4);

    lessonPage.navigateTo(2);
    String firstByte = lessonPage.recoverFirstByte();
    lessonPage.submitFirstByte(firstByte);

    assertThat(lessonPage.firstByteFeedback())
        .containsText("The response timing revealed the first byte");

    lessonPage.navigateTo(3);
    assertThat(lessonPage.getPage().locator(".lesson-page-solution:visible"))
        .containsText("Try all 256 first-byte values");

    lessonPage.navigateTo(5);
    assertThat(lessonPage.getPage().locator(".lesson-page-solution:visible"))
        .containsText("signature=ab010000");

    lessonPage.navigateTo(7);
    assertThat(lessonPage.getPage().locator(".lesson-page-solution:visible"))
        .containsText("verify-noisy");
  }

  @Test
  @DisplayName("Reject an incomplete mitigation and accept the constant-time comparison API")
  void shouldReviewTheMitigation() {
    lessonPage.navigateTo(8);

    lessonPage.submitMitigation("early-exit", "random-delay");
    assertThat(lessonPage.mitigationFeedback())
        .containsText("merely makes measurement harder");

    lessonPage.submitMitigation("early-exit", "message-digest");
    assertThat(lessonPage.mitigationFeedback())
        .containsText("MessageDigest.isEqual is the appropriate Java comparison");
  }

  @Test
  @EnabledIfSystemProperty(
      named = "webgoat.demo",
      matches = "true",
      disabledReason = "the response times of a busy build machine differ too much")
  @DisplayName("Recover the complete tag through response timing")
  void shouldRecoverTheTag() {
    lessonPage.navigateTo(4);
    lessonPage.submitTag("tag", "00000000");
    assertThat(lessonPage.tagFeedback("tag")).containsText("not correct");

    lessonPage.submitTag("tag", lessonPage.recoverTag());
    assertThat(lessonPage.tagFeedback("tag")).containsText("You reconstructed");
  }

  @Test
  @EnabledIfSystemProperty(
      named = "webgoat.demo",
      matches = "true",
      disabledReason = "needs thousands of requests and a quiet computer")
  @DisplayName("Recover the tag although the response times have random delays")
  void shouldRecoverTheNoisyTag() {
    lessonPage.navigateTo(6);
    lessonPage.submitTag("noisy-tag", "00000000");
    assertThat(lessonPage.tagFeedback("noisy-tag")).containsText("not correct");

    lessonPage.submitTag("noisy-tag", lessonPage.recoverNoisyTag());
    assertThat(lessonPage.tagFeedback("noisy-tag")).containsText("extracted the signal");
  }
}

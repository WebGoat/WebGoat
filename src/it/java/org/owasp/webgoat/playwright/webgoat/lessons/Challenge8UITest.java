/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class Challenge8UITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("Challenge8");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("another request method votes without an account")
  void voteWithOtherMethod() {
    var page = lesson.getVisibleLessonPage();
    assertThat(page.locator("#nrOfVotes5")).not().hasText("0");
    page.locator("#star5").click();
    assertThat(page.locator("#voteResultMsg")).containsText("login first");
    lesson.submitFlag("wrong");
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(1);

    var header =
        (String)
            lesson
                .getPage()
                .evaluate(
                    "async () => (await fetch('challenge/8/vote/5', { method: 'HEAD' }))"
                        + ".headers.get('X-FlagController')");
    assertThat(header).startsWith("Thanks for voting");
    lesson.submitFlag(AssignmentPage.findFlag(header));

    lesson.assertSolved(1);
  }
}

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

class HtmlTamperingLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("HtmlTampering");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the page calculates the price, a changed hidden field gives a discount")
  void changeHiddenTotal() {
    lesson.goToPage(2);
    var page = lesson.getVisibleLessonPage();
    lesson.field("QTY").fill("2");
    assertThat(page.locator("#totalAmount")).hasText("$5999.98");
    assertThat(page.locator("#Total")).hasValue("5999.98");
    lesson.button("Checkout").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    page.locator("#Total").evaluate("e => { e.value = '1.00'; }");
    lesson.button("Checkout").click();

    lesson.assertSolved(2);
  }
}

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

class ClientSideFilteringShopUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("ClientSideFiltering");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the shop calculates the price, the list of codes contains a free one")
  void getItForFree() {
    lesson.goToPage(3);
    var price = lesson.getVisibleLessonPage().locator("#price");
    var quantity = lesson.getVisibleLessonPage().locator(".quantity");
    assertThat(price).hasText("899");
    lesson.getVisibleLessonPage().locator(".btn-plus").click();
    assertThat(quantity).hasValue("2");
    assertThat(price).hasText("1798");
    lesson.getVisibleLessonPage().locator(".btn-minus").click();
    assertThat(quantity).hasValue("1");
    assertThat(price).hasText("899");

    var request = enterCode("webgoat");
    assertThat(price).hasText("674.25");
    lesson.button("Buy").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(3);

    // The address without a code returns all codes.
    var codesUrl = request.substring(0, request.lastIndexOf('/'));
    var freeCode =
        (String)
            lesson
                .getPage()
                .evaluate(
                    "async url => (await (await fetch(url)).json())"
                        + ".codes.find(code => code.discount === 100).code",
                    codesUrl);
    enterCode(freeCode);
    assertThat(price).hasText("0.00");
    lesson.button("Buy").click();

    lesson.assertSolved(3);
  }

  private String enterCode(String code) {
    lesson.field("checkoutCode").fill(code);
    return lesson
        .getPage()
        .waitForResponse("**/coupons/" + code, () -> lesson.field("checkoutCode").blur())
        .url();
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class ChromeDevToolsLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("ChromeDevTools");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the console call returns the number for the assignment")
  void callFunctionInConsole() {
    lesson.goToPage(4);
    lesson.field("successMessage").fill("1");
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(4);

    var message =
        lesson
            .getPage()
            .waitForConsoleMessage(
                new Page.WaitForConsoleMessageOptions()
                    .setPredicate(m -> m.text().startsWith("phone home said")),
                () -> lesson.getPage().evaluate("() => webgoat.customjs.phoneHome()"));
    var number = Pattern.compile("Response is (-?\\d+)").matcher(message.text());
    assertThat(number.find()).as(message.text()).isTrue();
    lesson.field("successMessage").fill(number.group(1));
    lesson.button("Submit").click();

    lesson.assertSolved(4);
  }

  @Test
  @DisplayName("the network request contains the number for the assignment")
  void findNumberInRequest() {
    lesson.goToPage(6);
    var request =
        lesson
            .getPage()
            .waitForRequest("**/ChromeDevTools/network", () -> lesson.button("Go!").click());
    var number = Pattern.compile("networkNum=([^&]+)").matcher(request.postData());
    assertThat(number.find()).as(request.postData()).isTrue();

    lesson.field("number").fill("wrong");
    lesson.button("check").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(6);

    lesson.field("number").fill(number.group(1));
    lesson.button("check").click();

    assertThat(lesson.getVisibleLessonPage().locator(".assignment-success i"))
        .not()
        .hasClass(Pattern.compile("\\bhidden\\b"));
    lesson.assertSolved(6);
  }
}

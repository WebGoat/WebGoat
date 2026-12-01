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

class CrossSiteScriptingStoredLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("CrossSiteScriptingStored");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the script in a comment runs and returns the number")
  void storedScript() {
    lesson.goToPage(3);
    var comments = lesson.getVisibleLessonPage().locator("#list .comment");
    assertThat(comments.first()).isVisible();
    post("A <b>safe</b> comment");
    assertThat(comments.first().locator("b")).hasText("safe");
    lesson.field("successMessage").fill("wrong");
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(3);

    var message =
        lesson
            .getPage()
            .waitForConsoleMessage(
                new Page.WaitForConsoleMessageOptions()
                    .setPredicate(m -> m.text().startsWith("phone home said")),
                () -> post("<script>webgoat.customjs.phoneHome()</script>"));
    var number = Pattern.compile("Response is (-?\\d+)").matcher(message.text());
    assertThat(number.find()).as(message.text()).isTrue();
    lesson.field("successMessage").fill(number.group(1));
    lesson.button("Submit").click();

    lesson.assertSolved(3);
  }

  private void post(String comment) {
    lesson.getVisibleLessonPage().getByPlaceholder("Add a comment").fill(comment);
    lesson.getVisibleLessonPage().locator("#postComment").click();
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.ArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class BypassRestrictionsLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("BypassRestrictions");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("changed form fields bypass the field restrictions")
  void bypassFieldRestrictions() {
    lesson.goToPage(2);
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    lesson.field("select").evaluate("e => { e.options[0].value = 'other'; }");
    lesson.field("radio").first().evaluate("e => { e.value = 'other'; }");
    lesson.field("checkbox").evaluate("e => { e.value = 'other'; }");
    lesson.field("shortInput").evaluate("e => e.removeAttribute('maxlength')");
    lesson.field("shortInput").fill("123456");
    lesson.field("readOnlyInput").evaluate("e => e.removeAttribute('readonly')");
    lesson.field("readOnlyInput").fill("changed");
    lesson.button("Submit").click();

    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("the page rejects invalid values, a changed page sends them")
  void bypassFrontendValidation() {
    var messages = new ArrayList<String>();
    lesson
        .getPage()
        .onDialog(
            dialog -> {
              messages.add(dialog.message());
              dialog.accept();
            });
    lesson.goToPage(3);
    for (int i = 1; i <= 7; i++) {
      lesson.field("field" + i).fill("<>");
    }
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    assertThat(messages).singleElement().asString().contains("field 1", "field 7");
    lesson.assertNotSolved(3);

    lesson.getPage().evaluate("() => { document.frontendValidation.onsubmit = null; }");
    lesson.getPage().evaluate("() => { document.frontendValidation.error.value = 0; }");
    lesson.button("Submit").click();

    lesson.assertSolved(3);
  }
}

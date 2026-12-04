/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

class CrossSiteScriptingLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("CrossSiteScripting");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the question about cookies solves the first assignment")
  void compareCookies() {
    lesson.goToPage(2);
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    lesson.field("checkboxAttack1").check();
    lesson.button("Submit").click();
    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("the script in the credit card number runs")
  void reflectedScript() {
    var messages = new ArrayList<String>();
    lesson
        .getPage()
        .onDialog(
            dialog -> {
              messages.add(dialog.message());
              dialog.accept();
            });
    lesson.goToPage(7);
    lesson.button("Purchase").click();
    assertThat(lesson.output()).containsText("We have charged credit card");
    lesson.assertNotSolved(7);

    lesson.field("field1").fill("<script>alert('reflected')</script>");
    lesson.button("Purchase").click();

    lesson.assertSolved(7);
    lesson.getPage().waitForCondition(() -> !messages.isEmpty());
    assertThat(messages).containsExactly("reflected");
  }

  @Test
  @DisplayName("the shopping cart updates the totals and sends the same fields")
  void shoppingCart() {
    lesson.goToPage(7);
    var totals = lesson.getVisibleLessonPage().locator(".xss-cart-line-total");
    var total = lesson.getVisibleLessonPage().locator("#xss-cart-total");
    assertThat(totals).hasText(new String[] {"$69.99", "$27.99", "$1,599.99", "$299.99"});
    assertThat(total).hasText("$1,997.96");

    lesson.field("QTY1").fill("2");
    assertThat(totals).hasText(new String[] {"$139.98", "$27.99", "$1,599.99", "$299.99"});
    assertThat(total).hasText("$2,067.95");

    var request =
        lesson
            .getPage()
            .waitForRequest(
                "**/CrossSiteScripting/attack5a?*", () -> lesson.button("Purchase").click());
    assertThat(request.url())
        .endsWith("?QTY1=2&QTY2=1&QTY3=1&QTY4=1&field1=4128+3214+0002+1999&field2=111");
    assertThat(lesson.output()).containsText("$2067.95");
  }

  @Test
  @DisplayName("the test route runs a script that returns the number")
  void domBasedScript() {
    lesson.goToPage(10);
    lesson.field("DOMTestRoute").fill("start.mvc#lesson/");
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(10);
    lesson.field("DOMTestRoute").fill("start.mvc#test/");
    lesson.button("Submit").click();
    lesson.assertSolved(10);

    var attack = lesson.getPage().context().newPage();
    var message =
        attack.waitForConsoleMessage(
            new Page.WaitForConsoleMessageOptions()
                .setPredicate(m -> m.text().startsWith("phone home said")),
            () ->
                Navigation.navigate(
                    attack,
                    webGoatUrl(
                        "start.mvc#test/<script>webgoat.customjs.phoneHome()<%2Fscript>")));
    var number = Pattern.compile("Response is (-?\\d+)").matcher(message.text());
    assertThat(number.find()).as(message.text()).isTrue();
    attack.close();

    lesson.goToPage(11);
    lesson.field("successMessage").fill("wrong");
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(11);
    lesson.field("successMessage").fill(number.group(1));
    lesson.button("Submit").click();
    lesson.assertSolved(11);
  }

  @Test
  @DisplayName("the quiz marks wrong and correct answers")
  void solveQuiz() {
    lesson.goToPage(12);
    lesson.answerQuiz(1, 3, 1, 2, 4);
    assertThat(lesson.quizQuestions("incorrect")).hasCount(1);
    lesson.assertNotSolved(12);

    lesson.answerQuiz(4, 3, 1, 2, 4);
    assertThat(lesson.quizQuestions("correct")).hasCount(5);
    lesson.assertSolved(12);
  }
}

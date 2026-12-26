/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import java.util.List;

public class MassAssignmentLessonPage extends LessonPage {

  public MassAssignmentLessonPage(Page page) {
    super(page);
  }

  /**
   * Saves the profile form with one extra parameter, the way a learner adds a field with the
   * browser's developer tools.
   */
  public void saveWithExtraField(String formId, String name, String value) {
    getPage()
        .evaluate(
            """
            ([formId, name, value]) => {
              const input = document.createElement('input');
              input.type = 'hidden';
              input.name = name;
              input.value = value;
              document.getElementById(formId).appendChild(input);
            }""",
            List.of(formId, name, value));
    getPage().locator("#" + formId + " button[type='submit']").click();
  }

  public void chooseFixes(String... fixes) {
    for (var fix : List.of("a", "b", "c", "d")) {
      getPage().locator("#ma-fix-" + fix).setChecked(List.of(fixes).contains(fix.toUpperCase()));
    }
    getPage().locator("#ma-fix-form button[type='submit']").click();
  }

  public void chooseTest(String test) {
    getPage().locator("#ma-test-" + test.toLowerCase()).check();
    getPage().locator("#ma-test-form button[type='submit']").click();
  }

  public Locator feedback(String formId) {
    return getPage().locator("#" + formId + " ~ .attack-feedback");
  }

  public Locator output(String formId) {
    return getPage().locator("#" + formId + " ~ .attack-output");
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("[data-quiz] input[name='question_0_solution']");
    page.locator(".quiz_question[data-question='0'] input[value='2']").check();
    page.locator(".quiz_question[data-question='1'] input[value='1']").check();
    page.locator(".quiz_question[data-question='2'] input[value='3']").check();
    page.locator(".quiz_question[data-question='3'] input[value='0']").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(4)");
  }
}

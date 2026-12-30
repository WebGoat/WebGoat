/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class EncryptedCursorLessonPage extends LessonPage {

  public EncryptedCursorLessonPage(Page page) {
    super(page);
  }

  /** The results that the search page shows. */
  public Locator results(String version) {
    return getPage().locator("#ec-search-" + version + " .ec-results-page");
  }

  /** Searches and returns the answer of the server, as the Network tab of the browser shows it. */
  public String search(String version, String text, int size) {
    var form = getPage().locator("#ec-search-" + version);
    form.locator("[name=q]").fill(text);
    form.locator("[name=size]").fill(String.valueOf(size));
    return getPage()
        .waitForResponse(
            r -> r.url().contains("/tickets/search"),
            () ->
                form.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search"))
                    .click())
        .text();
  }

  public Locator nextPageButton(String version) {
    return getPage().locator("#ec-search-" + version + " .ec-next");
  }

  public void nextPage(String version) {
    nextPageButton(version).click();
  }

  public void saveOwnTicket(String title) {
    getPage().locator("#ec-own-title").fill(title);
    getPage().locator("#ec-own-ticket button").click();
  }

  public Locator ownTicketMessage() {
    return getPage().locator("#ec-own-saved");
  }

  /** Opens the script on the current page, runs it with the extra code and returns the result. */
  public String runScriptOnPage(String find, String replacement, String extraCode) {
    var details = getPage().locator("details:visible");
    details.locator("summary").click();
    String script = details.locator("pre").textContent();
    if (!find.isEmpty()) {
      script = script.replace(find, replacement);
    }
    return (String) getPage().evaluate("(async () => {" + script + "\n" + extraCode + "})()");
  }

  public void submitTitle(String version, String title) {
    getPage().locator("#ec-" + version + "-title").fill(title);
    getPage().locator("#ec-" + version + "-form button").click();
  }

  public Locator feedback(String form) {
    return getPage().locator("#ec-" + form + "-form ~ .attack-feedback");
  }

  public Locator output(String form) {
    return getPage().locator("#ec-" + form + "-form ~ .attack-output");
  }

  public void explainReport(String report, String keys) {
    getPage().locator("#ec-report").fill(report);
    getPage().locator("#ec-keys").selectOption(keys);
    getPage().locator("#ec-own-form button").click();
  }

  public Locator reportExplanation() {
    return getPage().locator("#ec-own-result");
  }

  public void fix(String check, String nonce, String bound) {
    getPage().locator("#ec-check").selectOption(check);
    getPage().locator("#ec-nonce").selectOption(nonce);
    getPage().locator("#ec-bound").selectOption(bound);
    getPage().locator("#ec-fix-form button").click();
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("[data-quiz] input[name='question_0_solution']");
    int[] answers = {2, 0, 3, 1, 2};
    for (int i = 0; i < answers.length; i++) {
      page.locator(
              ".quiz_question[data-question='%d'] input[value='%d']".formatted(i, answers[i]))
          .check();
    }
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(5)");
  }
}

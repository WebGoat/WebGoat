/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class TheLinkCantChangeLessonPage extends LessonPage {

  public TheLinkCantChangeLessonPage(Page page) {
    super(page);
  }

  public void flagHunk(String id) {
    var prefix = id.split("-")[0];
    getPage().locator(".il-tab[data-prefix='" + prefix + "']").click();
    var box = getPage().locator(".il-hunk-flag[value='" + id + "']");
    box.waitFor();
    box.check();
  }

  public void submitReview() {
    getPage().locator("#il-review-form button[type='submit']").click();
  }

  public Locator reviewFeedback() {
    return getPage().locator("#il-review-form ~ .attack-feedback");
  }

  public void openInvoice(String id) {
    getPage().locator("#il-id").fill(id);
    getPage().locator("#il-open").click();
  }

  public Locator invoiceResponse() {
    return getPage().locator("#il-response");
  }

  public void submitCode(String code) {
    getPage().locator("#il-code").fill(code);
    getPage().locator("#il-count-form button[type='submit']").click();
  }

  public Locator countFeedback() {
    return getPage().locator("#il-count-form ~ .attack-feedback");
  }

  public void design(String value, String expiry, String scope, String plainId) {
    getPage().locator("#il-design-form input[name='value'][value='" + value + "']").check();
    getPage().locator("#il-design-form input[name='expiry'][value='" + expiry + "']").check();
    getPage().locator("#il-design-form input[name='scope'][value='" + scope + "']").check();
    getPage().locator("#il-design-form input[name='plainId'][value='" + plainId + "']").check();
    getPage().locator("#il-design-form button[type='submit']").click();
  }

  public Locator designFeedback() {
    return getPage().locator("#il-design-form ~ .attack-feedback");
  }

  public void chooseControls(String... controls) {
    var boxes = getPage().locator("#il-depth-form input[name='controls']");
    for (int i = 0; i < boxes.count(); i++) {
      boxes.nth(i).uncheck();
    }
    for (String control : controls) {
      getPage().locator("#il-depth-form input[value='" + control + "']").check();
    }
    getPage().locator("#il-depth-form button[type='submit']").click();
  }

  public Locator depthFeedback() {
    return getPage().locator("#il-depth-form ~ .attack-feedback");
  }

  public void fixTicket(String... criteria) {
    var boxes = getPage().locator("#il-ticket-form input[name='criteria']");
    for (int i = 0; i < boxes.count(); i++) {
      boxes.nth(i).uncheck();
    }
    for (String c : criteria) {
      getPage().locator("#il-ticket-form input[value='" + c + "']").check();
    }
    getPage().locator("#il-ticket-form button[type='submit']").click();
  }

  public Locator ticketFeedback() {
    return getPage().locator("#il-ticket-form ~ .attack-feedback");
  }

  public void checkDiff(String diff) {
    getPage().locator("#il-diff").fill(diff);
    getPage().locator("#il-check-diff").click();
  }

  public Locator ownAgentReport() {
    return getPage().locator("#il-own-report");
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("[data-quiz] input[name='question_0_solution']");
    page.locator(".quiz_question[data-question='0'] input[value='2']").check();
    page.locator(".quiz_question[data-question='1'] input[value='1']").check();
    page.locator(".quiz_question[data-question='2'] input[value='0']").check();
    page.locator(".quiz_question[data-question='3'] input[value='3']").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(4)");
  }
}

/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class GreenBuildOpenDoorLessonPage extends LessonPage {

  public GreenBuildOpenDoorLessonPage(Page page) {
    super(page);
  }

  public void flagHunk(String id) {
    var box = getPage().locator(".gb-hunk-flag[value='" + id + "']");
    box.waitFor();
    box.check();
  }

  public void submitReview() {
    getPage().locator("#gb-review-form button[type='submit']").click();
  }

  public Locator reviewFeedback() {
    return getPage().locator("#gb-review-form ~ .attack-feedback");
  }

  public void requestOrdersOf(String customer) {
    getPage().locator("#gb-customer").fill(customer);
    getPage().locator("#gb-send").click();
  }

  public Locator apiResponse() {
    return getPage().locator("#gb-response");
  }

  public void submitGateCode(String code) {
    getPage().locator("#gb-code").fill(code);
    getPage().locator("#gb-exploit-form button[type='submit']").click();
  }

  public Locator exploitFeedback() {
    return getPage().locator("#gb-exploit-form ~ .attack-feedback");
  }

  public void replayGuard(String... controls) {
    var boxes = getPage().locator("#gb-guard-form input[name='controls']");
    for (int i = 0; i < boxes.count(); i++) {
      boxes.nth(i).uncheck();
    }
    for (String control : controls) {
      getPage().locator("#gb-guard-form input[value='" + control + "']").check();
    }
    getPage().locator("#gb-guard-form button[type='submit']").click();
  }

  public Locator guardFeedback() {
    return getPage().locator("#gb-guard-form ~ .attack-feedback");
  }

  public Locator guardOutput() {
    return getPage().locator("#gb-guard-form ~ .attack-output");
  }

  public void checkDiff(String diff) {
    getPage().locator("#gb-diff").fill(diff);
    getPage().locator("#gb-check-diff").click();
  }

  public Locator ownAgentReport() {
    return getPage().locator("#gb-own-report");
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("[data-quiz] input[name='question_0_solution']");
    page.locator(".quiz_question[data-question='0'] input[value='1']").check();
    page.locator(".quiz_question[data-question='1'] input[value='3']").check();
    page.locator(".quiz_question[data-question='2'] input[value='0']").check();
    page.locator(".quiz_question[data-question='3'] input[value='2']").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(4)");
  }
}

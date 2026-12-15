/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class SupportSaidItsFineLessonPage extends LessonPage {

  public SupportSaidItsFineLessonPage(Page page) {
    super(page);
  }

  public void flagHunk(String id) {
    var prefix = id.split("-")[0];
    getPage().locator(".ss-tab[data-prefix='" + prefix + "']").click();
    var box = getPage().locator(".ss-hunk-flag[value='" + id + "']");
    box.waitFor();
    box.check();
  }

  public void submitReview() {
    getPage().locator("#ss-review-form button[type='submit']").click();
  }

  public Locator reviewFeedback() {
    return getPage().locator("#ss-review-form ~ .attack-feedback");
  }

  public void sendWebhook(boolean withSignature) {
    var box = getPage().locator("#ss-send-signature");
    if (withSignature) {
      box.check();
    } else {
      box.uncheck();
    }
    getPage().locator("#ss-send").click();
  }

  public Locator webhookResponse() {
    return getPage().locator("#ss-response");
  }

  public Locator orders() {
    return getPage().locator("#ss-orders");
  }

  public void checkOrder() {
    getPage().locator("#ss-ship-form button[type='submit']").click();
  }

  public Locator shipFeedback() {
    return getPage().locator("#ss-ship-form ~ .attack-feedback");
  }

  public void replayGate(String... controls) {
    var boxes = getPage().locator("#ss-gate-form input[name='controls']");
    for (int i = 0; i < boxes.count(); i++) {
      boxes.nth(i).uncheck();
    }
    for (String control : controls) {
      getPage().locator("#ss-gate-form input[value='" + control + "']").check();
    }
    getPage().locator("#ss-gate-form button[type='submit']").click();
  }

  public Locator gateFeedback() {
    return getPage().locator("#ss-gate-form ~ .attack-feedback");
  }

  public Locator gateOutput() {
    return getPage().locator("#ss-gate-form ~ .attack-output");
  }

  public void chooseHandler(String handler) {
    getPage().locator("#ss-depth-form input[value='" + handler + "']").check();
    getPage().locator("#ss-depth-form button[type='submit']").click();
  }

  public Locator depthFeedback() {
    return getPage().locator("#ss-depth-form ~ .attack-feedback");
  }

  public void checkDiff(String diff) {
    getPage().locator("#ss-diff").fill(diff);
    getPage().locator("#ss-check-diff").click();
  }

  public Locator ownAgentReport() {
    return getPage().locator("#ss-own-report");
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("[data-quiz] input[name='question_0_solution']");
    page.locator(".quiz_question[data-question='0'] input[value='2']").check();
    page.locator(".quiz_question[data-question='1'] input[value='0']").check();
    page.locator(".quiz_question[data-question='2'] input[value='3']").check();
    page.locator(".quiz_question[data-question='3'] input[value='1']").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(4)");
  }
}

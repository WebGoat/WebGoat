/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class AudienceConfusionLessonPage extends LessonPage {

  public AudienceConfusionLessonPage(Page page) {
    super(page);
  }

  public void signInToNotes() {
    getPage().locator("#ac-login").click();
    getPage().waitForCondition(() -> !getPage().locator("#ac-token1").inputValue().isBlank());
  }

  public void callNotes() {
    getPage().locator("#ac-call-notes").click();
  }

  public Locator notesResponse() {
    return getPage().locator("#ac-notes-response");
  }

  public void callBankAccount() {
    getPage().locator("#ac-bank-account-form button[type='submit']").click();
  }

  public Locator accountOutput() {
    return output("#ac-bank-account-form");
  }

  public void showNotesLog() {
    getPage().locator("#ac-load-log").click();
  }

  public String firstLoggedHeader() {
    var token = getPage().locator(".ac-log-token").first();
    token.waitFor();
    return token.textContent();
  }

  public void transfer(String token, String amount) {
    getPage().locator("#ac-token2").fill(token);
    getPage().locator("#ac-amount").fill(amount);
    getPage().locator("#ac-bank-transfer-form button[type='submit']").click();
  }

  public Locator transferOutput() {
    return output("#ac-bank-transfer-form");
  }

  public void applyConfig(String yaml) {
    getPage().locator("#ac-config-yaml").fill(yaml);
    getPage().locator("#ac-bank-config-form button[type='submit']").click();
  }

  public Locator configFeedback() {
    return getPage().locator("#ac-bank-config-form ~ .attack-feedback");
  }

  public Locator configOutput() {
    return output("#ac-bank-config-form");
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

  private Locator output(String form) {
    return getPage().locator(form + " ~ .attack-output");
  }
}

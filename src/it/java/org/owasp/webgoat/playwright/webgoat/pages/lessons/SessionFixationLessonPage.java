/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import java.util.List;
import java.util.Locale;

public class SessionFixationLessonPage extends LessonPage {

  public SessionFixationLessonPage(Page page) {
    super(page);
  }

  /** Opens the simulated portal without signing in and reads the anonymous session ID. */
  public void startSession() {
    getPage().locator("#sf-start-form button[type='submit']").click();
  }

  public String sessionIdFromStart() {
    return output("sf-start-form").locator(".sf-session-id").innerText().trim();
  }

  public void signInVictim(String sessionId) {
    getPage().locator("#sf-victim-sid").fill(sessionId);
    getPage().locator("#sf-victim-form button[type='submit']").click();
  }

  public void openPortal(String sessionId) {
    getPage().locator("#sf-portal-sid").fill(sessionId);
    getPage().locator("#sf-portal-form button[type='submit']").click();
  }

  public void chooseFixes(String... fixes) {
    for (var fix : List.of("a", "b", "c", "d", "e", "f")) {
      getPage()
          .locator("#sf-fix-" + fix)
          .setChecked(List.of(fixes).contains(fix.toUpperCase(Locale.ROOT)));
    }
    getPage().locator("#sf-fix-form button[type='submit']").click();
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
    page.locator(".quiz_question[data-question='0'] input[value='1']").check();
    page.locator(".quiz_question[data-question='1'] input[value='2']").check();
    page.locator(".quiz_question[data-question='2'] input[value='1']").check();
    page.locator(".quiz_question[data-question='3'] input[value='2']").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("[data-quiz] .quiz_question.correct:nth-of-type(4)");
  }
}

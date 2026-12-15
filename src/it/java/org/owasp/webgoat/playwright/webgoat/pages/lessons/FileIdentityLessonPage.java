/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class FileIdentityLessonPage extends LessonPage {

  public FileIdentityLessonPage(Page page) {
    super(page);
  }

  public void openProjectFile(String name) {
    getPage().locator(".fi-open[data-file='%s']".formatted(name)).click();
    getPage().waitForCondition(() -> getPage().locator("#fi-intro-filename").inputValue().equals(name));
  }

  public Locator introContent() {
    return getPage().locator("#fi-intro-content");
  }

  public void saveIntro(String path, String content) {
    getPage().locator("#fi-intro-filename").fill(path);
    introContent().fill(content);
    getPage().locator("#fi-intro-form button[type='submit']").click();
  }

  public Locator introFeedback() {
    return feedback("#fi-intro-form");
  }

  public void read(String path) {
    getPage().locator("#fi-read-filename").fill(path);
    getPage().locator("#fi-read-form button[type='submit']").click();
  }

  public Locator readFeedback() {
    return feedback("#fi-read-form");
  }

  public Locator readOutput() {
    return getPage().locator("#fi-read-form ~ .attack-output");
  }

  /** Opens the audit log and returns the settings path an administrator approved. */
  public String settingsPathFromAuditLog() {
    getPage().locator("#fi-show-audit").click();
    var target =
        getPage().locator(".fi-audit-target").filter(new Locator.FilterOptions().setHasText("settings.json")).first();
    target.waitFor();
    return target.textContent();
  }

  public void write(String path, String content) {
    getPage().locator("#fi-write-filename").fill(path);
    getPage().locator("#fi-write-content").fill(content);
    getPage().locator("#fi-write-form button[type='submit']").click();
  }

  public Locator writeFeedback() {
    return feedback("#fi-write-form");
  }

  public void runTool() {
    getPage().locator("#fi-invoke-form button[type='submit']").click();
  }

  public Locator toolFeedback() {
    return feedback("#fi-invoke-form");
  }

  public Locator toolOutput() {
    return getPage().locator("#fi-invoke-form ~ .attack-output");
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

  private Locator feedback(String form) {
    return getPage().locator(form + " ~ .attack-feedback");
  }
}
